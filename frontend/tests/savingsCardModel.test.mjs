import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { test } from "node:test";
import ts from "typescript";

const source = await readFile(
  new URL(
    "../src/pages/CustomerMonitoring/ComponentesCustumerMonitoring/SavingsGeneratedCard/savingsCardModel.ts",
    import.meta.url,
  ),
  "utf8",
);
const { outputText } = ts.transpileModule(source, {
  compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 },
});
const { getSavingsCardStatus, formatBrl, formatTariffBrlPerKwh } = await import(
  `data:text/javascript;base64,${Buffer.from(outputText).toString("base64")}`
);

const norm = (s) => s.replace(/[\u00a0\u202f]/g, " ");

test("status priority: loading wins over everything", () => {
  assert.equal(getSavingsCardStatus({ loading: true, error: null, hasData: true }), "loading");
  assert.equal(getSavingsCardStatus({ loading: true, error: "x", hasData: false }), "loading");
  assert.equal(getSavingsCardStatus({ loading: true, error: "x", hasData: null }), "loading");
});

test("status: error beats empty and success", () => {
  assert.equal(getSavingsCardStatus({ loading: false, error: "falha", hasData: true }), "error");
  assert.equal(getSavingsCardStatus({ loading: false, error: "falha", hasData: false }), "error");
  assert.equal(getSavingsCardStatus({ loading: false, error: "falha", hasData: null }), "error");
});

test("status: empty, success and unknown data", () => {
  assert.equal(getSavingsCardStatus({ loading: false, error: null, hasData: false }), "empty");
  assert.equal(getSavingsCardStatus({ loading: false, error: null, hasData: true }), "success");
  assert.equal(getSavingsCardStatus({ loading: false, error: null, hasData: null }), "loading");
});

test("formatBrl formats pt-BR currency", () => {
  assert.equal(norm(formatBrl(0)), "R$ 0,00");
  assert.equal(norm(formatBrl(1117.9)), "R$ 1.117,90");
  assert.equal(norm(formatBrl(1234567.891)), "R$ 1.234.567,89");
});

test("formatTariffBrlPerKwh keeps 2 to 3 decimals with /kWh suffix", () => {
  assert.equal(norm(formatTariffBrlPerKwh(0.759)), "R$ 0,759/kWh");
  assert.equal(norm(formatTariffBrlPerKwh(0.8)), "R$ 0,80/kWh");
});
