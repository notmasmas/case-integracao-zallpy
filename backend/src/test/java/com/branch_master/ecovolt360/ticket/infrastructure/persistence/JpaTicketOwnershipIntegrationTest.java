package com.branch_master.ecovolt360.ticket.infrastructure.persistence;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.ticket.domain.entity.Ticket;
import com.branch_master.ecovolt360.ticket.domain.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Clientes {@code c000} e suportes {@code d000} vêm de V9. Chamados {@code f000...0001} e
 * {@code f000...0002} vêm de V9 (atribuídos aos suportes 1 e 2). O chamado sem responsável
 * {@code 7777...7701} vem de V13.
 */
@Transactional
class JpaTicketOwnershipIntegrationTest extends AbstractIntegrationTest {

    private static final UUID CUSTOMER_A = UUID.fromString("c0000000-0000-0000-0000-000000000001");
    private static final UUID CUSTOMER_B = UUID.fromString("c0000000-0000-0000-0000-000000000002");
    private static final UUID TICKET_A = UUID.fromString("f0000000-0000-0000-0000-000000000001");
    private static final UUID TICKET_B = UUID.fromString("f0000000-0000-0000-0000-000000000002");
    private static final UUID SUPPORT_A = UUID.fromString("d0000000-0000-0000-0000-000000000001");
    private static final UUID SUPPORT_B = UUID.fromString("d0000000-0000-0000-0000-000000000002");
    private static final UUID UNASSIGNED_TICKET = UUID.fromString("77777777-7777-7777-7777-777777777701");

    @Autowired
    private TicketRepository ticketRepository;

    @Test
    void shouldNotReturnTicketOfAnotherCustomer() {
        assertTrue(ticketRepository.findByIdAndCustomerId(TICKET_A, CUSTOMER_B).isEmpty());
        assertTrue(ticketRepository.findByIdAndCustomerId(TICKET_A, CUSTOMER_A).isPresent());
    }

    @Test
    void shouldListOnlyTicketsOfTheCustomer() {
        List<UUID> tickets = ticketRepository.findByCustomerId(CUSTOMER_A).stream()
                .map(Ticket::getId)
                .toList();

        assertTrue(tickets.contains(TICKET_A));
        assertFalse(tickets.contains(TICKET_B));
    }

    @Test
    void shouldNotReturnTicketOfAnotherSupport() {
        assertTrue(ticketRepository.findByIdAndSupportId(TICKET_A, SUPPORT_B).isEmpty());
        assertTrue(ticketRepository.findByIdAndSupportId(TICKET_A, SUPPORT_A).isPresent());
    }

    @Test
    void shouldListOwnAndUnassignedTicketsButNotThoseOfAnotherSupport() {
        List<Ticket> visible = ticketRepository.findVisibleToSupport(SUPPORT_A);
        List<UUID> tickets = visible.stream().map(Ticket::getId).toList();

        assertTrue(tickets.contains(TICKET_A));
        assertTrue(tickets.contains(UNASSIGNED_TICKET));
        assertFalse(tickets.contains(TICKET_B));
        assertTrue(visible.stream().allMatch(t -> t.getSupportId() == null || SUPPORT_A.equals(t.getSupportId())));
    }

    @Test
    void shouldFindTicketVisibleToSupportOnlyWhenOwnOrUnassigned() {
        assertTrue(ticketRepository.findByIdVisibleToSupport(TICKET_A, SUPPORT_A).isPresent());
        assertTrue(ticketRepository.findByIdVisibleToSupport(UNASSIGNED_TICKET, SUPPORT_A).isPresent());
        assertTrue(ticketRepository.findByIdVisibleToSupport(TICKET_B, SUPPORT_A).isEmpty());
    }

    @Test
    void shouldListOnlyTicketsOfTheSupport() {
        List<UUID> tickets = ticketRepository.findBySupportId(SUPPORT_A).stream()
                .map(Ticket::getId)
                .toList();

        assertTrue(tickets.contains(TICKET_A));
        assertFalse(tickets.contains(TICKET_B));
    }
}
