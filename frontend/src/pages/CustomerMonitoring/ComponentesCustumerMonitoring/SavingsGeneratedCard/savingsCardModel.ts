export type SavingsCardStatus = "loading" | "error" | "empty" | "success";

const brlFormatter = new Intl.NumberFormat("pt-BR", {
  style: "currency",
  currency: "BRL",
});

const tariffFormatter = new Intl.NumberFormat("pt-BR", {
  style: "currency",
  currency: "BRL",
  minimumFractionDigits: 2,
  maximumFractionDigits: 3,
});

export function getSavingsCardStatus(input: {
  loading: boolean;
  error: string | null;
  hasData: boolean | null;
}): SavingsCardStatus {
  if (input.loading) return "loading";
  if (input.error !== null) return "error";
  if (input.hasData === false) return "empty";
  if (input.hasData === null) return "loading";
  return "success";
}

export function formatBrl(value: number): string {
  return brlFormatter.format(value);
}

export function formatTariffBrlPerKwh(value: number): string {
  return `${tariffFormatter.format(value)}/kWh`;
}
