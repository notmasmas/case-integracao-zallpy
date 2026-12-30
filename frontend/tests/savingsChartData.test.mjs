import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { test } from "node:test";
import ts from "typescript";

const source = await readFile(
  new URL(
    "../src/pages/CustomerMonitoring/ComponentesCustumerMonitoring/SavingsChart/savingsChartData.ts",
    import.meta.url,
  ),
  "utf8",
);
const { outputText } = ts.transpileModule(source, {
  compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 },
});
const { toSavingsChartData, SAVINGS_CHART_TITLE } = await import(
  `data:text/javascript;base64,${Buffer.from(outputText).toString("base64")}`
);

test("exposes the chart title", () => {
  assert.equal(SAVINGS_CHART_TITLE, "Economia Gerada (R$)");
});

test("empty input yields empty data", () => {
  assert.deepEqual(toSavingsChartData([]), { rows: [], series: [] });
});

test("one project keeps one row per API bucket", () => {
  const { rows, series } = toSavingsChartData([
    {
      projectId: "p1",
      projectName: "Casa",
      series: [
        { label: "2026-12-14T09:00:00", amountBrl: 1.5 },
        { label: "2026-12-14T10:00:00", amountBrl: 2 },
        { label: "2026-12-14T11:00:00", amountBrl: 0 },
      ],
    },
  ]);
  assert.deepEqual(series, [{ key: "p1", label: "Casa" }]);
  assert.deepEqual(rows, [
    { key: "2026-12-14T09:00:00", totalBrl: 1.5, valuesBrl: { p1: 1.5 } },
    { key: "2026-12-14T10:00:00", totalBrl: 2, valuesBrl: { p1: 2 } },
    { key: "2026-12-14T11:00:00", totalBrl: 0, valuesBrl: { p1: 0 } },
  ]);
});

test("two projects with different buckets fill zeros and sort chronologically", () => {
  const { rows, series } = toSavingsChartData([
    {
      projectId: "a",
      projectName: "A",
      series: [
        { label: "2026-03-01T00:00:00", amountBrl: 30 },
        { label: "2026-01-01T00:00:00", amountBrl: 10 },
      ],
    },
    {
      projectId: "b",
      projectName: "B",
      series: [
        { label: "2026-02-01T00:00:00", amountBrl: 5.25 },
        { label: "2026-03-01T00:00:00", amountBrl: 7 },
      ],
    },
  ]);
  assert.deepEqual(series.map((s) => s.key), ["a", "b"]);
  assert.deepEqual(rows.map((r) => r.key), [
    "2026-01-01T00:00:00",
    "2026-02-01T00:00:00",
    "2026-03-01T00:00:00",
  ]);
  assert.deepEqual(rows[0].valuesBrl, { a: 10, b: 0 });
  assert.deepEqual(rows[1].valuesBrl, { a: 0, b: 5.25 });
  assert.deepEqual(rows[2].valuesBrl, { a: 30, b: 7 });
  assert.deepEqual(rows.map((r) => r.totalBrl), [10, 5.25, 37]);
});

test("accepts amounts sent as strings by the API (BigDecimal) and rounds the stack total", () => {
  const { rows } = toSavingsChartData([
    { projectId: "a", projectName: "A", series: [{ label: "2026-01-01T00:00:00", amountBrl: "0.1" }] },
    { projectId: "b", projectName: "B", series: [{ label: "2026-01-01T00:00:00", amountBrl: "0.2" }] },
  ]);
  assert.deepEqual(rows[0].valuesBrl, { a: 0.1, b: 0.2 });
  assert.equal(rows[0].totalBrl, 0.3);
});
