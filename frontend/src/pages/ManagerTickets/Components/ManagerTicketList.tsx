import { Box, Button, Flex, Icon, Text } from "@chakra-ui/react";
import { FiArrowRight } from "react-icons/fi";
import { categoryLabel, type CustomerTicket } from "../../../api/tickets";
import TicketStatusBadge from "../../../components/TicketStatusBadge";
import styles from "../ManagerTickets.module.css";

type ManagerTicketListProps = {
  tickets: CustomerTicket[];
  onSelect: (ticket: CustomerTicket) => void;
};

// Renderiza os chamados na ordem em que o back-end os devolve, sem filtrar nem
// reordenar. Não há ações de atendimento: o gerente só abre os detalhes.
function ManagerTicketList({ tickets, onSelect }: ManagerTicketListProps) {
  return (
    <Box as="ul" className={styles.list} aria-label="Chamados da equipe">
      {tickets.map((ticket) => (
        <Box as="li" key={ticket.id} className={styles.card}>
          <Flex className={styles.cardTop}>
            <Flex className={styles.cardMeta}>
              <Text as="span" className={styles.ticketId}>
                {ticket.id}
              </Text>
              <Text as="span" className={styles.category}>
                {categoryLabel(ticket.category)}
              </Text>
              <TicketStatusBadge status={ticket.status} />
            </Flex>
            <Button
              type="button"
              size="xs"
              variant="plain"
              className={styles.detailsButton}
              aria-label={`Ver detalhes do chamado ${ticket.title}`}
              onClick={() => onSelect(ticket)}
            >
              Ver detalhes
              <Icon as={FiArrowRight} boxSize="4" aria-hidden="true" />
            </Button>
          </Flex>
          <Flex className={styles.cardDetails}>
            <Text as="h2" className={styles.ticketTitle}>
              {ticket.title}
            </Text>
            <Text className={styles.description}>{ticket.description}</Text>
            <Text className={styles.footer}>
              <span>Atribuído a: {ticket.supportName}</span>
              <span className={styles.separator} aria-hidden="true">
                |
              </span>
              <span>
                Aberto: <span className={styles.date}>{ticket.createdAt}</span>
              </span>
            </Text>
          </Flex>
        </Box>
      ))}
    </Box>
  );
}

export default ManagerTicketList;
