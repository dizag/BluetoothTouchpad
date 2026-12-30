// Takes parts out of worker.js of the extension. It runs only in a browser, so it cannot be imported.
import fs from "node:fs";
import path from "node:path";

/**
 * The defaults and the named [functions] of worker.js.
 * @param surroundings by name, the variables of worker.js outside these functions that they use
 */
export function originalWorker(extension, functions, surroundings = {}) {
    const source = fs.readFileSync(path.resolve(extension, "js/worker.js"), "utf8");
    const upTo = (start, end) => {
        const from = source.indexOf(start), to = source.indexOf(end, from);
        if (from < 0 || to < 0) throw new Error(`worker.js has no "${start}"`);
        return source.slice(from, to + end.length);
    };
    const declared = name => upTo(source.match(`(async )?function ${name}\\(`)?.[0] ?? name, "\n}");
    const parts = [
        upTo("const DEFAULTS =", "\n};"),
        upTo("const INNER =", "];"),
        ...functions.map(declared),
    ];
    const body = `const SR = 24000; ${parts.join("\n")}; return {DEFAULTS, ${functions}};`;
    return new Function(...Object.keys(surroundings), body)(...Object.values(surroundings));
}
