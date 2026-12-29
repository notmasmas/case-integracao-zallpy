import type { ProjectIndicatorsPeriod } from "../../../../api/projects";

/** Período escolhido no filtro da tela de monitoramento. */
export type MonitoringPeriod = "day" | "month" | "year";

export const DEFAULT_MONITORING_PERIOD: MonitoringPeriod = "month";

export const monitoringPeriodOptions: {
  value: MonitoringPeriod;
  /** Sigla exibida no botão. */
  label: string;
  /** Texto do tooltip e da legenda do gráfico. */
  description: string;
  /** Valor do parâmetro `period` de GET /projects/{projectId}/indicators. */
  apiPeriod: ProjectIndicatorsPeriod;
}[] = [
  { value: "day", label: "LTFH", description: "Últimas 24h", apiPeriod: "DAY" },
  { value: "month", label: "MTD", description: "Últimos 30 dias", apiPeriod: "MONTH" },
  { value: "year", label: "YTD", description: "Últimos 12 meses", apiPeriod: "YEAR" },
];

export function monitoringPeriodOption(period: MonitoringPeriod) {
  return (
    monitoringPeriodOptions.find((option) => option.value === period) ??
    monitoringPeriodOptions[1]
  );
}
