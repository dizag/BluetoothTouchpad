// Writes the data against which the magnifier's own way from a Bulgarian text to sounds is tested: what the original
// code of the extension makes of each text in voice-sentences.txt, and the entries of its dictionaries that they touch.
// Usage: node tools/voice-golden.mjs <folder of the extension>
import fs from "node:fs";
import path from "node:path";
import zlib from "node:zlib";
import {fileURLToPath, pathToFileURL} from "node:url";

const [extension] = process.argv.slice(2);
if (!extension) {
    console.error("usage: node tools/voice-golden.mjs <folder of the extension>");
    process.exit(1);
}
const tools = path.dirname(fileURLToPath(import.meta.url));
const target = path.join(tools, "../magnifier-core/src/jvmTest/resources/voice");

const original = name => path.resolve(extension, name);
const bytes = name => fs.readFileSync(original(name));
const text = name => bytes(name).toString("utf8");
const load = name => import(pathToFileURL(original(name)));

const {Lexicon} = await load("js/g2p/lexicon.js");
const {createG2P, parseEnLex} = await load("js/g2p/text.js");
const {aloneText} = await load("js/g2p/normalize.js");
const {createStress} = await load("js/stress.js");
const ort = await load("vendor/ort-1.20.1/ort.wasm.min.mjs");
ort.env.wasm.numThreads = 1;
ort.env.wasm.wasmPaths = `${pathToFileURL(original("vendor/ort-1.20.1")).href}/`;

/** worker.js runs only in a browser, so the parts that are needed are taken out of its source. */
const worker = (source => {
    const upTo = (start, end) => {
        const from = source.indexOf(start), to = source.indexOf(end, from);
        if (from < 0 || to < 0) throw new Error(`worker.js has no "${start}"`);
        return source.slice(from, to + end.length);
    };
    const parts = [
        upTo("const DEFAULTS =", "\n};"),
        upTo("function pieces(", "\n}"),
        upTo("function pauseFit(", "\n}"),
    ];
    return new Function(`const SR = 24000; ${parts.join("\n")}; return {DEFAULTS, pieces, pauseFit};`)();
})(text("js/worker.js"));

const symbols = JSON.parse(text("models/symbols.json"));
const symbolIds = new Map(symbols.map((symbol, id) => [symbol, id]));
const stressParts = JSON.parse(text("stress/models.json")).small.parts;
const stressModel = await ort.InferenceSession.create(new Uint8Array(Buffer.concat(
    Array.from({length: stressParts}, (_, part) => bytes(`stress/small.onnx.part${String(part).padStart(2, "0")}`)),
)));

/** The dictionaries as the original reads them. A piece keeps its number, so those left out are empty lines. */
const whole = {
    bg: new Map(Object.entries(JSON.parse(text("g2p/acronyms.json")).bg)),
    latin: new Map(Object.entries(JSON.parse(text("g2p/acronyms.json")).latin)),
    numbers: new Map(Object.entries(JSON.parse(text("g2p/num_stress.json")))),
    words: parseEnLex(zlib.gunzipSync(bytes("g2p/en_bg.tsv.gz")).toString("utf8")),
    pieces: text("stress/vocab.txt").split("\n"),
};
if ([...whole.bg.keys()].some(key => whole.latin.has(key))) throw new Error("an acronym is in both alphabets");

/** A map or a set that remembers what was found in it. */
const watched = (entries, found) => new Proxy(entries, {
    get(all, name) {
        if (name !== "get" && name !== "has") return Reflect.get(all, name, all);
        return key => {
            if (all.has(key)) found.add(key);
            return all[name](key);
        };
    },
});

/** Runs the original on [data]. What it finds there is collected in [found]. */
function reader(data, found) {
    const lexicon = new Lexicon({}, data.pieces.join("\n"));
    lexicon.f = watched(data.numbers, found.numbers);
    lexicon.w = watched(lexicon.w, found.known);
    const g2p = createG2P({
        lex: lexicon,
        en: watched(data.words, found.words),
        acr: {bg: watched(data.bg, found.bg), latin: watched(data.latin, found.latin)},
    });
    const stress = createStress({vocabText: data.pieces.join("\n"), lex: lexicon, g2p});

    async function choices(batch) {
        const tokens = [1, batch.ids.length], letters = [batch.Nw, batch.L], vowels = [batch.Nw, batch.V];
        const whole = (values, shape) => new ort.Tensor("int64", BigInt64Array.from(values.flat(), BigInt), shape);
        const {logits} = await stressModel.run({
            ids: whole(batch.ids, tokens),
            att: whole(batch.ids.map(() => 1), tokens),
            tok_word: whole(batch.tok_word, tokens),
            chars: whole(batch.chars, letters),
            vpos: whole(batch.vpos, vowels),
            vmask: new ort.Tensor("bool", Uint8Array.from(batch.vmask.flat()), vowels),
            cap: new ort.Tensor("float32", Float32Array.from(batch.cap), [batch.Nw]),
        });
        return Array.from({length: batch.Nw}, (_, word) => {
            const scores = Array.from(logits.data.slice(word * batch.V, (word + 1) * batch.V));
            return scores.indexOf(Math.max(...scores));
        });
    }

    function sounds(piece) {
        const ids = [0];
        for (const sound of g2p.textToIpa(piece).replaceAll("-", " ")) {
            if (symbolIds.has(sound)) ids.push(symbolIds.get(sound));
        }
        return ids;
    }

    /** A sound loud enough to be kept whole, so that only the pause is added to it. */
    const pause = piece => worker.pauseFit(new Float32Array(720).fill(1), piece, 1, worker.DEFAULTS).pad / 24000;

    async function read(text) {
        const alone = aloneText(text.trim());
        const {feats, state} = stress.prepare(alone ?? text.trim());
        const batches = [];
        for (const batch of feats) {
            batch?.ids.forEach(id => found.pieces.add(id));
            batches.push(batch && {...batch, choices: await choices(batch)});
        }
        const chosen = batches.map(batch => batch && batch.choices.map(choice => [choice, 1]));
        const stressed = stress.finish(state, chosen).text;
        return {
            alone,
            normal: g2p.normalize(text),
            batches,
            stressed,
            pieces: worker.pieces(stressed, worker.DEFAULTS)
                .map(piece => ({piece, pause: pause(piece), ids: sounds(piece)})),
        };
    }

    /** The original gives up on some texts, and so must the port. */
    return text => read(text).catch(error => {
        if (!(error instanceof RangeError)) throw error;
        return null;
    });
}

const unescaped = line => line.replace(/\\(?:u([0-9A-F]{4})|(.))/g, (_, code, letter) =>
    code ? String.fromCharCode(parseInt(code, 16)) : {n: "\n", t: "\t", e: "", "\\": "\\"}[letter]);
const escaped = value => value.replace(/\\|^ | $|[^\S ]|\p{Cf}|(?<!\p{L})\p{M}/gu, character =>
    character === "\\" ? "\\\\" : "\\u" + character.charCodeAt(0).toString(16).toUpperCase().padStart(4, "0"));

function sentences() {
    const all = [];
    let kind = "";
    for (const line of fs.readFileSync(path.join(tools, "voice-sentences.txt"), "utf8").split("\n")) {
        if (line.startsWith("# ")) kind = line.slice(2);
        else if (line) all.push({kind, text: unescaped(line)});
    }
    return all;
}

/** One line for each thing the port is asked for: its name, a tab and the value. */
function described({kind, text}, result) {
    const lines = [["kind", kind], ["text", escaped(text)]];
    if (!result) return [...lines, ["fails", ""]];
    if (result.alone !== null) lines.push(["alone", escaped(result.alone)]);
    lines.push(["normal", escaped(result.normal)]);
    for (const batch of result.batches) {
        lines.push(["batch", batch ? [
            [batch.Nw, batch.L, batch.V], batch.ids, batch.tok_word, batch.chars.flat(), batch.vpos.flat(),
            batch.vmask.flat(), batch.cap, batch.choices,
        ].map(numbers => numbers.join(" ")).join("|") : ""]);
    }
    lines.push(["stressed", escaped(result.stressed)]);
    for (const {piece, pause, ids} of result.pieces) {
        lines.push(["piece", `${pause}|${ids.join(" ")}|${escaped(piece)}`]);
    }
    return lines;
}

const nothingFound = () => Object.fromEntries(
    ["bg", "latin", "numbers", "words", "known", "pieces"].map(name => [name, new Set()]),
);

async function golden(data, found) {
    const read = reader(data, found), blocks = [];
    for (const sentence of sentences()) {
        blocks.push(described(sentence, await read(sentence.text)).map(line => line.join("\t")).join("\n") + "\n");
    }
    return blocks.join("\n");
}

const found = nothingFound();
const result = await golden(whole, found);

const touched = (entries, keys) => new Map([...entries].filter(([key]) => keys.has(key)));
const special = ["[UNK]", "[CLS]", "[SEP]"];
const small = {
    bg: touched(whole.bg, found.bg),
    latin: touched(whole.latin, found.latin),
    numbers: touched(whole.numbers, found.numbers),
    words: touched(whole.words, found.words),
    pieces: whole.pieces.map((piece, id) =>
        found.pieces.has(id) || found.known.has(piece.normalize("NFC")) || special.includes(piece) ? piece : ""),
};
if (await golden(small, nothingFound()) !== result) throw new Error("the small dictionaries give another result");

const table = entries => [...entries].map(entry => entry.join("\t") + "\n").join("");
const numbered = list => table([...list.entries()].filter(([, value]) => value));
fs.mkdirSync(target, {recursive: true});
for (const [name, content] of Object.entries({
    "golden.tsv": result,
    "acronyms.tsv": table([...small.bg, ...small.latin]),
    "number-stress.tsv": table(small.numbers),
    "latin-words.tsv": table(small.words),
    "stress-pieces.tsv": numbered(small.pieces),
    "symbols.tsv": numbered(symbols),
})) fs.writeFileSync(path.join(target, name), content);

const kinds = Map.groupBy(sentences(), sentence => sentence.kind);
console.log([...kinds].map(([kind, all]) => `${kind} ${all.length}`).join(", "));
