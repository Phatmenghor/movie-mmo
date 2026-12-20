import { readFileSync, readdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { join } from "node:path";
import ts from "typescript";

const src = fileURLToPath(new URL("../src/", import.meta.url));
const decode = (path) =>
  new TextDecoder("utf-8", { fatal: true }).decode(readFileSync(path));
const fail = (message) => {
  throw new Error(message);
};
function readDictionary(locale) {
  const filename = join(src, "i18n/messages", locale + ".json");
  const raw = decode(filename);
  JSON.parse(raw);
  const ast = ts.parseJsonText(filename, raw);
  const map = new Map();
  function visit(node, scope = []) {
    if (ts.isStringLiteral(node)) {
      const key = scope.join(".");
      if (!node.text.trim()) fail(locale + ": empty value for " + key);
      if (/\{\{/.test(node.text.replace(/\{\{[a-zA-Z_][\w]*\}\}/g, "")))
        fail(locale + ": malformed placeholder in " + key);
      map.set(key, node.text);
      return;
    }
    if (!ts.isObjectLiteralExpression(node))
      fail(locale + ": invalid dictionary entry " + scope.join("."));
    const names = new Set();
    for (const property of node.properties) {
      if (
        !ts.isPropertyAssignment(property) ||
        !ts.isStringLiteral(property.name)
      )
        fail(locale + ": invalid key");
      if (names.has(property.name.text))
        fail(
          locale +
            ": duplicate key " +
            [...scope, property.name.text].join("."),
        );
      names.add(property.name.text);
      visit(property.initializer, [...scope, property.name.text]);
    }
  }
  visit(ast.statements[0].expression);
  return map;
}
const en = readDictionary("en");
const km = readDictionary("km");
const vars = (value) =>
  [...value.matchAll(/\{\{([a-zA-Z_][\w]*)\}\}/g)]
    .map((match) => match[1])
    .sort()
    .join(",");
for (const [key, value] of en) {
  if (!km.has(key)) fail("km: missing " + key);
  if (vars(value) !== vars(km.get(key)))
    fail("placeholder mismatch for " + key);
}
for (const key of km.keys()) if (!en.has(key)) fail("en: missing " + key);

function walk(folder) {
  for (const entry of readdirSync(folder, { withFileTypes: true })) {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) walk(path);
    if (!entry.isFile() || !/\.tsx?$/.test(entry.name)) continue;
    const source = ts.createSourceFile(
      path,
      decode(path),
      ts.ScriptTarget.Latest,
      true,
    );
    function visit(node) {
      if (
        ts.isCallExpression(node) &&
        (node.expression.getText(source) === "t" ||
          node.expression.getText(source).endsWith(".t"))
      ) {
        const input = node.arguments[0];
        if (input) {
          const choices = ts.isConditionalExpression(input)
            ? [input.whenTrue, input.whenFalse]
            : [input];
          for (const choice of choices)
            if (ts.isStringLiteral(choice) && !en.has(choice.text)) {
              fail(path + ": unknown translation key " + choice.text);
            }
        }
      }
      ts.forEachChild(node, visit);
    }
    visit(source);
  }
}
walk(src);
console.log(
  en.size +
    " equivalent English/Khmer translation keys passed UTF-8, JSON, duplicate and interpolation checks.",
);
