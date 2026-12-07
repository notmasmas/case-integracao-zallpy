import { Box, Button, Flex, Heading, Text } from "@chakra-ui/react";
import { useEffect, useState } from "react";
import {
  useManagerFilterOptions,
  useManagerTickets,
  type CustomerTicket,
} from "../../api/tickets";
import TicketDetailsModal from "../../components/TicketDetailsModal/TicketDetailsModal";
import ManagerTicketFilters from "./Components/ManagerTicketFilters";
import {
  emptySelection,
  selectionToFilters,
  type FilterSelection,
} from "./Components/filterSelection";
import ManagerTicketList from "./Components/ManagerTicketList";
import styles from "./ManagerTickets.module.css";

// "Chamados da equipe" (US08): consulta somente leitura dos chamados de todos
// os suportes. O estado dos filtros fica só nesta tela.
function ManagerTickets() {
  const [selection, setSelection] = useState<FilterSelection>(emptySelection);
  const filters = selectionToFilters(selection);
  const { tickets, error, loading, reload } = useManagerTickets(filters);
  const filterOptions = useManagerFilterOptions();
  const [selectedTicket, setSelectedTicket] = useState<CustomerTicket | null>(null);
  const [reloadOnClose, setReloadOnClose] = useState(false);
  const hasFilters = Boolean(filters.status || filters.supportId);

  useEffect(() => {
    if (selectedTicket) {
      document.body.classList.add(styles.modalOpen);
    } else {
      document.body.classList.remove(styles.modalOpen);
    }

    return () => document.body.classList.remove(styles.modalOpen);
  }, [selectedTicket]);

  function closeDetails() {
    setSelectedTicket(null);
    if (reloadOnClose) {
      setReloadOnClose(false);
      reload();
    }
  }

  function renderContent() {
    if (loading) {
      return (
        <Text className={styles.feedback} role="status">
          Carregando chamados...
        </Text>
      );
    }

    if (error) {
      return (
        <Flex className={styles.feedbackBox} role="alert">
          <Text className={styles.feedback}>{error}</Text>
          <Button type="button" size="sm" className={styles.retryButton} onClick={reload}>
            Tentar novamente
          </Button>
        </Flex>
      );
    }

    if (tickets.length === 0) {
      return (
        <Text className={styles.feedback} role="status">
          {hasFilters
            ? "Nenhum chamado corresponde aos filtros selecionados."
            : "Não existem chamados para consulta."}
        </Text>
      );
    }

    return <ManagerTicketList tickets={tickets} onSelect={setSelectedTicket} />;
  }

  return (
    <Flex as="section" className={styles.page} aria-labelledby="manager-tickets-title">
      {selectedTicket !== null && (
        <Box className={styles.backdrop} onClick={closeDetails} aria-hidden="true" />
      )}

      <TicketDetailsModal
        ticket={selectedTicket}
        onClose={closeDetails}
        onTicketUnavailable={() => setReloadOnClose(true)}
        readOnly
      />

      <Box as="header" className={styles.header}>
        <Heading as="h1" id="manager-tickets-title" className={styles.title}>
          Chamados
        </Heading>
        <Text className={styles.subtitle}>
          Fila de atendimento dos chamados da equipe.
        </Text>
      </Box>

      <ManagerTicketFilters
        selection={selection}
        options={filterOptions.options}
        loading={filterOptions.loading}
        error={filterOptions.error}
        onChange={setSelection}
      />

      <Box aria-live="polite" aria-busy={loading}>
        {renderContent()}
      </Box>
    </Flex>
  );
}

export default ManagerTickets;
