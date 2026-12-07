import { Button, Flex, NativeSelect, Text } from "@chakra-ui/react";
import {
  noSupportLabel,
  UNASSIGNED_SUPPORT_FILTER,
  type ManagerFilterOptions,
} from "../../../api/tickets";
import { ticketStatusLabels } from "../../../models/ticketStatus";
import styles from "../ManagerTickets.module.css";
import {
  ALL_OPTION,
  emptySelection,
  PLACEHOLDER_OPTION,
  selectionToFilters,
  type FilterSelection,
} from "./filterSelection";

type ManagerTicketFiltersProps = {
  selection: FilterSelection;
  options: ManagerFilterOptions;
  loading: boolean;
  error: string | null;
  onChange: (selection: FilterSelection) => void;
};

// Cada select aplica o filtro assim que a opção é escolhida.
function ManagerTicketFilters({
  selection,
  options,
  loading,
  error,
  onChange,
}: ManagerTicketFiltersProps) {
  const disabled = loading || error !== null;
  const filters = selectionToFilters(selection);
  const hasFilters = Boolean(filters.status || filters.supportId);

  function selectClassName(value: string) {
    return value === PLACEHOLDER_OPTION
      ? `${styles.select} ${styles.selectEmpty}`
      : styles.select;
  }

  return (
    <Flex className={styles.filters} role="group" aria-label="Filtros dos chamados">
      <NativeSelect.Root size="sm" width={{ base: "100%", md: "12rem" }} disabled={disabled}>
        <NativeSelect.Field
          aria-label="Filtrar por suporte responsável"
          className={selectClassName(selection.supportId)}
          value={selection.supportId}
          onChange={(event) =>
            onChange({ ...selection, supportId: event.target.value })
          }
        >
          <option value={PLACEHOLDER_OPTION} disabled hidden>
            Suporte responsável
          </option>
          <option value={ALL_OPTION}>Todos</option>
          <option value={UNASSIGNED_SUPPORT_FILTER}>{noSupportLabel}</option>
          {options.supports.map((support) => (
            <option key={support.id} value={support.id}>
              {support.name}
            </option>
          ))}
        </NativeSelect.Field>
        <NativeSelect.Indicator />
      </NativeSelect.Root>

      <NativeSelect.Root size="sm" width={{ base: "100%", md: "12rem" }} disabled={disabled}>
        <NativeSelect.Field
          aria-label="Filtrar por status do chamado"
          className={selectClassName(selection.status)}
          value={selection.status}
          onChange={(event) =>
            onChange({ ...selection, status: event.target.value })
          }
        >
          <option value={PLACEHOLDER_OPTION} disabled hidden>
            Status do chamado
          </option>
          <option value={ALL_OPTION}>Todos</option>
          {options.statuses.map((status) => (
            <option key={status} value={status}>
              {ticketStatusLabels[status]}
            </option>
          ))}
        </NativeSelect.Field>
        <NativeSelect.Indicator />
      </NativeSelect.Root>

      {hasFilters && (
        <Button
          type="button"
          size="sm"
          variant="plain"
          className={styles.clearButton}
          onClick={() => onChange(emptySelection)}
        >
          Limpar filtros
        </Button>
      )}

      {error && (
        <Text className={styles.filtersError} role="status">
          {error}
        </Text>
      )}
    </Flex>
  );
}

export default ManagerTicketFilters;
