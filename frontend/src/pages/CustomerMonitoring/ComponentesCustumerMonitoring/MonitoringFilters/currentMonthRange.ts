const dateKeyFormat = new Intl.DateTimeFormat("en-CA", {
  year: "numeric",
  month: "2-digit",
  day: "2-digit",
  timeZone: "America/Sao_Paulo",
});

// A data já é de calendário: formatar em UTC evita que ela volte um dia.
const monthYearFormat = new Intl.DateTimeFormat("pt-BR", {
  month: "long",
  year: "numeric",
  timeZone: "UTC",
});

/**
 * Intervalo do mês corrente no horário de Brasília,
 * por exemplo "01 a 30 de novembro de 2026".
 */
export function formatCurrentMonthRange(now: Date = new Date()): string {
  const [year, month] = dateKeyFormat.format(now).split("-").map(Number);
  const lastDay = new Date(Date.UTC(year, month, 0)).getUTCDate();
  const monthYear = monthYearFormat.format(new Date(Date.UTC(year, month - 1, 1)));

  return `01 a ${String(lastDay).padStart(2, "0")} de ${monthYear}`;
}
