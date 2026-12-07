import type { ManagerTicketFilters } from "../../../api/tickets";
import type { TicketStatus } from "../../../models/ticketStatus";

// Valor de cada select: "" é o placeholder (estado inicial, não selecionável),
// ALL_OPTION é "Todos" (sem filtro) e qualquer outro valor é um filtro.
export const PLACEHOLDER_OPTION = "";
export const ALL_OPTION = "ALL";

export type FilterSelection = {
  supportId: string;
  status: string;
};

export const emptySelection: FilterSelection = {
  supportId: PLACEHOLDER_OPTION,
  status: PLACEHOLDER_OPTION,
};

function toFilterValue(value: string): string | undefined {
  return value === PLACEHOLDER_OPTION || value === ALL_OPTION ? undefined : value;
}

// Converte a seleção da tela nos filtros enviados à API: placeholder e "Todos"
// não viram parâmetro.
export function selectionToFilters(selection: FilterSelection): ManagerTicketFilters {
  return {
    supportId: toFilterValue(selection.supportId),
    status: toFilterValue(selection.status) as TicketStatus | undefined,
  };
}
