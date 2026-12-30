// Writes the data against which the magnifier's work around the voice model is tested: how long the original code of the
// extension holds each sound, and what it makes of the wave that comes out. The models are not needed: their answers are
// made up here, and the test makes up the same.
// Usage: node tools/sound-golden.mjs <folder of the extension>
import fs from "node:fs";
import path from "node:path";
import {fileURLToPath} from "node:url";
import {originalWorker} from "./original-worker.mjs";

const [extension] = process.argv.slice(2);
if (!extension) {
    console.error("usage: node tools/sound-golden.mjs <folder of the extension>");
    process.exit(1);
}
const target = path.join(path.dirname(fileURLToPath(import.meta.url)), "../magnifier-core/src/jvmTest/resources/voice");
const symbols = JSON.parse(fs.readFileSync(path.resolve(extension, "models/symbols.json"), "utf8"));

/** A whole sentence in the hands of the original, with [durations] and [wave] in the place of what the models answer. */
async function sentence({sounds = "а", durations = [1, 1], wave = new Float32Array(720), text = "."}) {
    const surroundings = {
        SYM: new Map(symbols.map((symbol, id) => [symbol, id])),
        HASV: true,
        I64: (values, shape) => ({values, shape}),
        ort: {Tensor: class {}},
        g2p: {textToIpa: () => sounds},
        textSess: {run: async () => ({dur: {data: Float32Array.from(durations)}})},
        decSess: {inputNames: [], run: async () => ({wav: {data: wave}})},
    };
    const {synthSentence, DEFAULTS} =
        originalWorker(extension, ["frames", "deEss", "gatePauses", "pauseFit", "synthSentence"], surroundings);
    return {...await synthSentence(text, 1, 0, DEFAULTS, true), pause: DEFAULTS.endPause[text]};
}

const BLOCK = 240, EVERY = 37;

/** Blocks of noise, each with its level and how many neighbours are averaged: 1 hisses, 16 hums. */
function noise(blocks) {
    const wave = new Float32Array(blocks.length * BLOCK), last = new Array(16).fill(0);
    let seed = 1;
    for (let i = 0; i < wave.length; i++) {
        const [level, width] = blocks[Math.floor(i / BLOCK)];
        seed = (seed * 48271) % 2147483647;
        last.unshift(seed % 2001 - 1000);
        last.pop();
        wave[i] = last.slice(0, width).reduce((sum, value) => sum + value, 0) / width / 1000 * level;
    }
    return wave;
}

const times = (count, block) => Array(count).fill(block);
const lengths = [
    ["vˈɔda", [7.5, 1, 2, 0.25, 1.75, 0.5]],
    ["da sɔl, i", [2.5, 1.5, 3.5, 2.25, 4, 2.5, 1.5, 0.125, 3.375, 2.75]],
    ["a … a ", [0.125, 0.25, 6.125, 0.5, 2.5, 1.5, 4.25]],
];
const waves = [
    [[...times(12, [0.001, 1]), ...times(6, [0.25, 16]), ...times(4, [0.125, 1]), ...times(11, [0.0005, 16])], "."],
    [[...times(3, [0.5, 1]), ...times(5, [1, 4]), ...times(2, [0.0625, 2])], "?"],
    [times(2, [0.25, 4]), "…"],
];
const lines = [];
for (const [sounds, durations] of lengths) {
    const ids = [0, ...[...sounds].map(sound => symbols.indexOf(sound))];
    if (ids.includes(-1) || ids.length !== durations.length) throw new Error(`"${sounds}" does not fit`);
    const {info} = await sentence({sounds, durations});
    lines.push(["frames", [ids, durations, info.frames].map(numbers => numbers.join(" ")).join("|")]);
}
for (const [blocks, text] of waves) {
    const {wav, pause} = await sentence({wave: noise(blocks), text});
    const shown = wav.filter((_, at) => at % EVERY === 0);
    const values = [blocks.map(block => block.join("x")).join(" "), pause, wav.length, [...shown].join(" ")];
    lines.push(["wave", values.join("|")]);
}
fs.writeFileSync(path.join(target, "sound.tsv"), lines.map(line => line.join("\t") + "\n").join(""));
