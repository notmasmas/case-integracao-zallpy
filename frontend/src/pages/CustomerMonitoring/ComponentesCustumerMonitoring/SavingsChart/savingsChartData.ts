// Sem imports de valor: o teste transpila só este arquivo.

export type SavingsChartSeries = { key: string; label: string };
export type SavingsChartRow = {
  /** Label da API (ex. "2026-12-14T10:00:00"), chave estável da barra. */
  key: string;
  totalBrl: number;
  /** R$ de cada projeto, indexado por SavingsChartSeries.key. */
  valuesBrl: Record<string, number>;
};
export type SavingsChartInput = {
  projectId: string;
  projectName: string;
  /** savings.series da API: R$ por barra, já calculado no backend. */
  series: { label: string; amountBrl: number }[];
}[];

export const SAVINGS_CHART_TITLE = "Economia Gerada (R$)";

const round2 = (value: number) => Math.round(value * 100) / 100;

/**
 * Alinha as séries de um ou mais projetos pelo label da API, em ordem cronológica.
 * Projeto sem valor em uma barra conta 0 nela. O total só soma os segmentos empilhados.
 */
export function toSavingsChartData(projects: SavingsChartInput): {
  rows: SavingsChartRow[];
  series: SavingsChartSeries[];
} {
  const series = projects.map((p) => ({ key: p.projectId, label: p.projectName }));
  // Labels ISO ordenam corretamente como texto.
  const labels = [...new Set(projects.flatMap((p) => p.series.map((s) => s.label)))].sort();

  const rows = labels.map((label) => {
    const valuesBrl: Record<string, number> = {};
    let totalBrl = 0;
    for (const project of projects) {
      const point = project.series.find((s) => s.label === label);
      // A API manda BigDecimal; pode chegar como string.
      const value = point ? Number(point.amountBrl) : 0;
      valuesBrl[project.projectId] = value;
      totalBrl += value;
    }
    return { key: label, totalBrl: round2(totalBrl), valuesBrl };
  });

  return { rows, series };
}
