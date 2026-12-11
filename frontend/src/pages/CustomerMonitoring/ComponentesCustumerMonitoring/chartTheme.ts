// O Recharts recebe as cores como atributos SVG, onde `var(--...)` não é
// resolvido de forma confiável, então os valores espelham os tokens de
// `index.css` e do Figma.
export const chartColors = {
  lime: "#c4d83a", // --color-primary
  green: "#6cd43b", // --color-accent-green
  darkGreen: "#079455",
  orange: "#fdb022",
  grid: "#ededed",
  axisText: "#616161",
} as const;

export const axisTick = {
  fill: chartColors.axisText,
  fontSize: 12,
} as const;

export const formatKwh = (value: number) =>
  value.toLocaleString("pt-BR", {
    minimumFractionDigits: 1,
    maximumFractionDigits: 1,
  });
