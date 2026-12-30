import type { ProjectIndicators } from "../../../../api/projects";
import type { GenerationPoint } from "../DailyGenerationChart/DailyGenerationChart";

export type EnergyUnit = ProjectIndicators["energy"]["unit"];

/** Título do gráfico conforme o tamanho de cada barra devolvido pela API. */
export const generationTitles: Record<EnergyUnit, string> = {
  HOUR: "Geração por hora (kWh)",
  DAY: "Geração diária (kWh)",
  WEEK: "Geração semanal (kWh)",
  MONTH: "Geração mensal (kWh)",
};

/** Rótulo do selo com o valor da última barra (o intervalo em andamento). */
export const currentBucketLabels: Record<EnergyUnit, string> = {
  HOUR: "Última hora",
  DAY: "Hoje",
  WEEK: "Esta semana",
  MONTH: "Este mês",
};

// Os labels da API são LocalDateTime no horário de Brasília, sem fuso
// (ex. "2026-12-14T10:00:00"). Lemos as partes direto do texto e formatamos em UTC,
// para o navegador não deslocar a data pelo fuso local.
type LabelParts = { year: number; month: number; day: number; hour: number };

function parseLabel(label: string): LabelParts | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}))?/.exec(label);
  if (!match) {
    return null;
  }
  return {
    year: Number(match[1]),
    month: Number(match[2]),
    day: Number(match[3]),
    hour: match[4] ? Number(match[4]) : 0,
  };
}

const pad = (value: number) => String(value).padStart(2, "0");

const shortMonthFormat = new Intl.DateTimeFormat("pt-BR", { month: "short", timeZone: "UTC" });
const longMonthFormat = new Intl.DateTimeFormat("pt-BR", {
  month: "long",
  year: "numeric",
  timeZone: "UTC",
});

function toUtcDate({ year, month, day }: LabelParts): Date {
  return new Date(Date.UTC(year, month - 1, day));
}

function axisLabel(parts: LabelParts, unit: EnergyUnit, index: number): string {
  switch (unit) {
    case "HOUR":
      // 24 barras: uma marca a cada 3 horas.
      return parts.hour % 3 === 0 ? `${pad(parts.hour)}h` : "";
    case "DAY":
      return index % 5 === 0 ? `${pad(parts.day)}/${pad(parts.month)}` : "";
    case "WEEK":
      return `${pad(parts.day)}/${pad(parts.month)}`;
    case "MONTH":
      return `${shortMonthFormat.format(toUtcDate(parts)).replace(".", "")}/${String(parts.year).slice(2)}`;
  }
}

function tooltipLabel(parts: LabelParts, unit: EnergyUnit): string {
  const dayMonth = `${pad(parts.day)}/${pad(parts.month)}`;
  switch (unit) {
    case "HOUR":
      return `${dayMonth} · ${pad(parts.hour)}h às ${pad((parts.hour + 1) % 24)}h`;
    case "DAY":
      return `${dayMonth}/${parts.year}`;
    case "WEEK":
      return `Semana de ${dayMonth}`;
    case "MONTH":
      return longMonthFormat.format(toUtcDate(parts));
  }
}

/**
 * Rótulos de um label da API para gráficos que mostram todas as barras no eixo
 * (ex. barras horizontais da economia): curto para o eixo e completo para o tooltip.
 */
export function bucketLabels(label: string, unit: EnergyUnit): { short: string; full: string } {
  const parts = parseLabel(label);
  if (!parts) {
    return { short: label, full: label };
  }
  const short =
    unit === "HOUR"
      ? `${pad(parts.hour)}h`
      : unit === "MONTH"
        ? axisLabel(parts, unit, 0)
        : `${pad(parts.day)}/${pad(parts.month)}`;
  return { short, full: tooltipLabel(parts, unit) };
}

const round2 = (value: number) => Math.round(value * 100) / 100;

/**
 * Junta as séries de um ou mais projetos em barras do gráfico, alinhadas pelo label da API.
 * Projetos sem leitura em um intervalo contam como 0 nele.
 */
export function buildGenerationPoints(
  projects: { id: string; indicators: ProjectIndicators }[],
  unit: EnergyUnit,
): GenerationPoint[] {
  const valuesByLabel = new Map<string, Record<string, number>>();

  for (const { id, indicators } of projects) {
    for (const bucket of indicators.energy.series) {
      const values = valuesByLabel.get(bucket.label) ?? {};
      values[id] = Number(bucket.kwh);
      valuesByLabel.set(bucket.label, values);
    }
  }

  // Labels ISO ordenam corretamente como texto.
  const labels = [...valuesByLabel.keys()].sort();

  return labels.map((label, index) => {
    const values = valuesByLabel.get(label) ?? {};
    const valuesKwh: Record<string, number> = {};
    for (const { id } of projects) {
      valuesKwh[id] = values[id] ?? 0;
    }
    const parts = parseLabel(label);

    return {
      key: label,
      axisLabel: parts ? axisLabel(parts, unit, index) : label,
      tooltipLabel: parts ? tooltipLabel(parts, unit) : label,
      totalKwh: round2(Object.values(valuesKwh).reduce((total, kwh) => total + kwh, 0)),
      valuesKwh,
    };
  });
}
