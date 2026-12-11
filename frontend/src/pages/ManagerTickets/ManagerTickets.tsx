import { useEffect, useState } from "react";
import {
  Box,
  Button,
  Flex,
  Heading,
  NativeSelect,
  Text,
} from "@chakra-ui/react";
import { BsArrowRight } from "react-icons/bs";
import { MdClose } from "react-icons/md";
import {
  categoryLabel,
  getManagerTicket,
  getManagerTicketMessages,
  isTicketUnavailableError,
  useManagerFilterOptions,
  useManagerTickets,
  type CustomerTicket,
  type ManagerTicketsFilters,
} from "../../api/tickets";
import TicketStatusBadge from "../../components/TicketStatusBadge";
import TicketDetailsModal from "../../components/TicketDetailsModal/TicketDetailsModal";
import type { TicketStatus } from "../../models/ticketStatus";
import { toaster } from "../../components/ui/toaster";
// Reaproveita o backdrop e o bloqueio de scroll do modal da fila do suporte.
import "../TicketsQueue/TicketsQueue.css";
import styles from "./ManagerTickets.module.css";

type FilterSelection = {
  supportId: string;
  status: string;
};

const emptySelection: FilterSelection = { supportId: "", status: "" };

// Envia à consulta apenas os filtros escolhidos.
function buildManagerTicketsQuery(selection: FilterSelection): ManagerTicketsFilters {
  const query: ManagerTicketsFilters = {};
  if (selection.supportId) {
    query.supportId = selection.supportId;
  }
  if (selection.status) {
    query.status = selection.status as TicketStatus;
  }
  return query;
}

function hasAssignedSupport(ticket: CustomerTicket): boolean {
  return Boolean(ticket.supportName?.trim()) && ticket.supportName !== "Não atribuído";
}

type FilterSelectProps = {
  label: string;
  placeholder: string;
  value: string;
  options: { value: string; label: string }[];
  disabled: boolean;
  onChange: (value: string) => void;
};

function FilterSelect({
  label,
  placeholder,
  value,
  options,
  disabled,
  onChange,
}: FilterSelectProps) {
  const active = value !== "";

  return (
    <Flex className={active ? `${styles.filter} ${styles.filterActive}` : styles.filter}>
      <NativeSelect.Root size="sm" className={styles.filterSelect} disabled={disabled}>
        <NativeSelect.Field
          aria-label={label}
          className={styles.filterField}
          value={value}
          onChange={(event) => onChange(event.target.value)}
        >
          <option value="">{placeholder}</option>
          {options.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </NativeSelect.Field>
        <NativeSelect.Indicator />
      </NativeSelect.Root>
      {active && (
        <Button
          type="button"
          size="xs"
          variant="ghost"
          minW="auto"
          p="1"
          className={styles.filterClear}
          aria-label={`Remover filtro de ${label.toLowerCase()}`}
          onClick={() => onChange("")}
        >
          <MdClose aria-hidden="true" />
        </Button>
      )}
    </Flex>
  );
}

function ManagerTickets() {
  const [selection, setSelection] = useState<FilterSelection>(emptySelection);
  const { options: filterOptions, error: filterOptionsError } = useManagerFilterOptions();
  const { tickets, error, loading, reload } = useManagerTickets(
    buildManagerTicketsQuery(selection),
  );
  const [openingTicketId, setOpeningTicketId] = useState<string | null>(null);
  const [selectedTicket, setSelectedTicket] = useState<CustomerTicket | null>(null);
  const [unavailableTicketId, setUnavailableTicketId] = useState<string | null>(null);

  const hasFilters = selection.supportId !== "" || selection.status !== "";

  useEffect(() => {
    if (selectedTicket) {
      document.body.classList.add("modal-open");
    } else {
      document.body.classList.remove("modal-open");
    }
    return () => document.body.classList.remove("modal-open");
  }, [selectedTicket]);

  async function openTicket(ticket: CustomerTicket) {
    if (openingTicketId) {
      return;
    }
    setUnavailableTicketId(null);
    setOpeningTicketId(ticket.id);
    try {
      setSelectedTicket(await getManagerTicket(ticket.id));
    } catch (requestError) {
      if (isTicketUnavailableError(requestError)) {
        setUnavailableTicketId(ticket.id);
      } else {
        toaster.create({
          type: "error",
          title: "Não foi possível abrir o chamado",
          description: "Tente novamente.",
        });
      }
    } finally {
      setOpeningTicketId(null);
    }
  }

  function updateSelection(key: keyof FilterSelection, value: string) {
    setSelection((current) => ({ ...current, [key]: value }));
  }

  function renderContent() {
    if (error) {
      return (
        <Flex className={styles.state} role="alert">
          <Text>{error}</Text>
          <Button
            type="button"
            size="sm"
            className={styles.retryButton}
            onClick={reload}
          >
            Tentar novamente
          </Button>
        </Flex>
      );
    }

    if (loading) {
      return <Text className={styles.state}>Carregando chamados...</Text>;
    }

    if (tickets.length === 0) {
      return (
        <Text className={styles.state}>
          {hasFilters
            ? "Nenhum chamado corresponde aos filtros selecionados."
            : "Não existem chamados para consulta"}
        </Text>
      );
    }

    return (
      <Box as="ul" className={styles.list}>
        {tickets.map((ticket) => (
          <Box as="li" key={ticket.id}>
            <Flex
              as="article"
              className={styles.card}
              aria-labelledby={`manager-ticket-${ticket.id}`}
              onClick={() => openTicket(ticket)}
            >
              <Flex className={styles.cardBody}>
                <Flex className={styles.cardMeta}>
                  <Text as="span" className={styles.cardId}>
                    {ticket.id}
                  </Text>
                  <Text as="span" className={styles.cardCategory}>
                    {categoryLabel(ticket.category)}
                  </Text>
                  <TicketStatusBadge status={ticket.status} />
                </Flex>
                <Heading as="h3" id={`manager-ticket-${ticket.id}`} className={styles.cardTitle}>
                  {ticket.title}
                </Heading>
                <Text className={styles.cardDescription}>{ticket.description}</Text>
                <Flex as="dl" className={styles.cardInfo}>
                  <Flex className={styles.cardInfoItem}>
                    <dt>Atribuído a:</dt>
                    <dd>{hasAssignedSupport(ticket) ? ticket.supportName : "Sem responsável"}</dd>
                  </Flex>
                  {ticket.customerName && (
                    <Flex className={styles.cardInfoItem}>
                      <dt>Cliente:</dt>
                      <dd>{ticket.customerName}</dd>
                    </Flex>
                  )}
                  <Flex className={styles.cardInfoItem}>
                    <dt>Aberto:</dt>
                    <dd className={styles.cardDate}>{ticket.createdAt}</dd>
                  </Flex>
                </Flex>
              </Flex>
              <Button
                type="button"
                variant="plain"
                size="xs"
                className={styles.detailsButton}
                aria-label={`Ver detalhes do chamado ${ticket.title}`}
                loading={openingTicketId === ticket.id}
                onClick={(event) => {
                  event.stopPropagation();
                  openTicket(ticket);
                }}
              >
                Ver detalhes
                <BsArrowRight aria-hidden="true" />
              </Button>
            </Flex>
          </Box>
        ))}
      </Box>
    );
  }

  return (
    <Flex as="section" className={styles.page} aria-labelledby="manager-tickets-title">
      {selectedTicket !== null && (
        <div className="modal-backdrop" onClick={() => setSelectedTicket(null)} />
      )}

      <TicketDetailsModal
        ticket={selectedTicket}
        onClose={() => setSelectedTicket(null)}
        readOnly
        loadMessages={getManagerTicketMessages}
      />

      <Box as="header" className={styles.header}>
        <Heading as="h1" id="manager-tickets-title" className={styles.title}>
          Chamados
        </Heading>
        <Text className={styles.subtitle}>Fila de atendimento dos chamados da equipe.</Text>
      </Box>

      <Flex className={styles.filters} role="group" aria-label="Filtros dos chamados">
        <FilterSelect
          label="Suporte responsável"
          placeholder="Suporte responsável"
          value={selection.supportId}
          options={filterOptions?.supports ?? []}
          disabled={filterOptions === null}
          onChange={(value) => updateSelection("supportId", value)}
        />
        <FilterSelect
          label="Status do chamado"
          placeholder="Status do chamado"
          value={selection.status}
          options={filterOptions?.statuses ?? []}
          disabled={filterOptions === null}
          onChange={(value) => updateSelection("status", value)}
        />
      </Flex>

      {filterOptionsError && (
        <Text className={styles.state} role="status">
          {filterOptionsError}
        </Text>
      )}

      {unavailableTicketId && (
        <Flex className={styles.unavailable} role="alert">
          <Text>
            Chamado indisponível. Ele pode ter sido removido ou não está mais acessível.
          </Text>
          <Button
            type="button"
            size="xs"
            variant="ghost"
            minW="auto"
            p="1"
            aria-label="Fechar aviso"
            onClick={() => setUnavailableTicketId(null)}
          >
            <MdClose aria-hidden="true" />
          </Button>
        </Flex>
      )}

      <Box aria-live="polite" aria-busy={loading}>
        {renderContent()}
      </Box>
    </Flex>
  );
}

export default ManagerTickets;
