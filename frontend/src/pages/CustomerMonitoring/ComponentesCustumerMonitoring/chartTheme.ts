// O Recharts recebe as cores como atributos SVG, onde `var(--...)` não é
// resolvido de forma confiável, então os valores espelham os tokens de
// `index.css` e do Figma.
export const chartColors = {
  lime: "#c4d83a", // --color-primary
  green: "#6cd43b", // --color-accent-green
  grid: "#ededed",
  axisText: "#616161",
  /** Separador branco entre os segmentos das barras empilhadas. */
  segmentSeparator: "#ffffff",
} as const;

// Uma cor por projeto nas barras empilhadas de "Todos".
// Começa pelas cores da marca e segue com tons bem distintos entre si.
export const projectColors = [
  "#c4d83a", // --color-primary
  "#079455",
  "#fdb022",
  "#0e7490",
  "#7c3aed",
  "#be123c",
] as const;

export function projectColor(index: number): string {
  return projectColors[index % projectColors.length];
}

export const axisTick = {
  fill: chartColors.axisText,
  fontSize: 12,
} as const;

export const formatKwh = (value: number) =>
  value.toLocaleString("pt-BR", {
    minimumFractionDigits: 1,
    maximumFractionDigits: 1,
  });
