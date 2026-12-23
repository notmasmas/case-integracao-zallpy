package com.branch_master.ecovolt360.ticket.application.service;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.ticket.application.dto.TicketBodyAssignDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketBodyCategoryDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketBodyEvaluateDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketBodyStatusDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketDetailsDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketSummaryDTO;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyAssignedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyClosedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyEvaluatedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketClosedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketNotEvaluatedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketNotFoundException;
import com.branch_master.ecovolt360.ticket.domain.entity.Ticket;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketCategory;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;
import com.branch_master.ecovolt360.ticket.domain.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Chamados {@code f000} e usuários {@code b1}/{@code b2} vêm de V9 e V12.
 * O chamado sem responsável {@code 7777...7701} e o suporte {@code 2222...2222} / {@code 4444...4444}
 * vêm de V13 e V11.
 */
@Transactional
class TicketServiceIntegrationTest extends AbstractIntegrationTest {

    private static final UUID UNASSIGNED_TICKET = UUID.fromString("77777777-7777-7777-7777-777777777701");
    private static final UUID SUPPORT_USER = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID SUPPORT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID OTHER_SUPPORT_USER = UUID.fromString("b2000000-0000-0000-0000-000000000002");
    private static final UUID PENDING_TICKET = UUID.fromString("f0000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_SUPPORT_TICKET = UUID.fromString("f0000000-0000-0000-0000-000000000002");
    private static final UUID PENDING_SUPPORT_USER = UUID.fromString("b2000000-0000-0000-0000-000000000001");
    private static final UUID PENDING_CUSTOMER_USER = UUID.fromString("b1000000-0000-0000-0000-000000000001");
    private static final UUID CLOSED_TICKET = UUID.fromString("f0000000-0000-0000-0000-000000000006");
    private static final UUID CLOSED_SUPPORT_USER = UUID.fromString("b2000000-0000-0000-0000-000000000006");
    private static final UUID RESOLVED_TICKET = UUID.fromString("f0000000-0000-0000-0000-000000000005");
    private static final UUID RESOLVED_CUSTOMER_USER = UUID.fromString("b1000000-0000-0000-0000-000000000005");
    private static final UUID RESOLVED_SUPPORT_USER = UUID.fromString("b2000000-0000-0000-0000-000000000005");
    private static final UUID WAITING_TICKET = UUID.fromString("f0000000-0000-0000-0000-000000000004");
    private static final UUID WAITING_CUSTOMER_USER = UUID.fromString("b1000000-0000-0000-0000-000000000004");

    @Autowired
    private TicketService ticketService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldAssignUnassignedTicket() {
        TicketDetailsDTO result = ticketService.assignTicket(
                SUPPORT_USER, UNASSIGNED_TICKET, new TicketBodyAssignDTO(TicketCategory.EQUIPMENT));

        Ticket stored = ticketRepository.findById(UNASSIGNED_TICKET).orElseThrow();
        assertEquals(UNASSIGNED_TICKET, result.id());
        assertEquals(TicketCategory.EQUIPMENT, stored.getCategory());
        assertEquals(SUPPORT_ID, stored.getSupportId());
    }

    @Test
    void shouldRejectAssignWhenAnotherSupportAlreadyOwnsTheTicket() {
        assertThrows(TicketAlreadyAssignedException.class, () -> ticketService.assignTicket(
                OTHER_SUPPORT_USER, PENDING_TICKET, new TicketBodyAssignDTO(TicketCategory.ACCESS)));
    }

    @Test
    void shouldRejectAssignWhenTicketIsClosedOrResolved() {
        assertThrows(TicketClosedException.class, () -> ticketService.assignTicket(
                SUPPORT_USER, CLOSED_TICKET, new TicketBodyAssignDTO(TicketCategory.OTHER)));
        assertThrows(TicketClosedException.class, () -> ticketService.assignTicket(
                SUPPORT_USER, RESOLVED_TICKET, new TicketBodyAssignDTO(TicketCategory.OTHER)));
    }

    @Test
    void shouldUpdateStatusForTheAssignedSupport() {
        TicketDetailsDTO result = ticketService.updateStatus(
                PENDING_SUPPORT_USER, PENDING_TICKET, new TicketBodyStatusDTO(TicketStatus.IN_PROGRESS));

        assertEquals(TicketStatus.IN_PROGRESS, result.status());
    }

    @Test
    void shouldRejectStatusChangeWhenTicketIsClosed() {
        assertThrows(TicketAlreadyClosedException.class, () -> ticketService.updateStatus(
                CLOSED_SUPPORT_USER, CLOSED_TICKET, new TicketBodyStatusDTO(TicketStatus.IN_PROGRESS)));
    }

    @Test
    void shouldCloseTicketOnEvaluationAndRejectReopen() {
        jdbcTemplate.update(
                "update tickets set is_evaluated = false, evaluate = null, evaluate_comment = null where id = ?",
                RESOLVED_TICKET);

        TicketDetailsDTO evaluated = ticketService.evaluateTicket(
                RESOLVED_CUSTOMER_USER,
                RESOLVED_TICKET,
                new TicketBodyEvaluateDTO(5, "Atendimento excelente"));

        assertEquals(TicketStatus.CLOSED, evaluated.status());
        assertEquals(5, evaluated.evaluate());
        assertTrue(evaluated.isEvaluated());
        assertThrows(TicketAlreadyClosedException.class, () -> ticketService.updateStatus(
                RESOLVED_SUPPORT_USER, RESOLVED_TICKET, new TicketBodyStatusDTO(TicketStatus.IN_PROGRESS)));
    }

    @Test
    void shouldRejectASecondEvaluation() {
        assertThrows(TicketAlreadyEvaluatedException.class, () -> ticketService.evaluateTicket(
                RESOLVED_CUSTOMER_USER, RESOLVED_TICKET, new TicketBodyEvaluateDTO(4, "De novo")));
    }

    @Test
    void shouldRejectEvaluationOfAnOpenTicket() {
        assertThrows(TicketNotEvaluatedException.class, () -> ticketService.evaluateTicket(
                PENDING_CUSTOMER_USER, PENDING_TICKET, new TicketBodyEvaluateDTO(3, "Cedo demais")));
    }

    @Test
    void shouldResumeOnlyWhenWaitingForTheCustomer() {
        TicketDetailsDTO resumed = ticketService.resumeAfterCustomerReply(WAITING_CUSTOMER_USER, WAITING_TICKET);
        assertEquals(TicketStatus.IN_PROGRESS, resumed.status());

        TicketDetailsDTO unchanged = ticketService.resumeAfterCustomerReply(PENDING_CUSTOMER_USER, PENDING_TICKET);
        assertEquals(TicketStatus.PENDING, unchanged.status());
    }

    // SCRUM-216: suporte vê os próprios chamados e os sem responsável, nunca os de outro suporte.
    @Test
    void shouldListOwnAndUnassignedTicketsForTheSupport() {
        List<UUID> tickets = ticketService.listAvailableSupportTickets(PENDING_SUPPORT_USER).stream()
                .map(TicketSummaryDTO::id)
                .toList();

        assertTrue(tickets.contains(PENDING_TICKET));
        assertTrue(tickets.contains(UNASSIGNED_TICKET));
        assertFalse(tickets.contains(OTHER_SUPPORT_TICKET));
    }

    @Test
    void shouldOpenMessagesOfOwnAndUnassignedTicketsOnly() {
        assertEquals(0, ticketService.listSupportMessages(PENDING_SUPPORT_USER, PENDING_TICKET, 0).page());
        assertEquals(0, ticketService.listSupportMessages(PENDING_SUPPORT_USER, UNASSIGNED_TICKET, 0).page());
        assertThrows(TicketNotFoundException.class,
                () -> ticketService.listSupportMessages(PENDING_SUPPORT_USER, OTHER_SUPPORT_TICKET, 0));
    }

    @Test
    void shouldRejectStatusChangeOnTicketOfAnotherSupport() {
        assertThrows(TicketNotFoundException.class, () -> ticketService.updateStatus(
                OTHER_SUPPORT_USER, PENDING_TICKET, new TicketBodyStatusDTO(TicketStatus.IN_PROGRESS)));
        assertEquals(TicketStatus.PENDING, ticketRepository.findById(PENDING_TICKET).orElseThrow().getStatus());
    }

    @Test
    void shouldKeepManagerAccessToMessagesOfAnyTicket() {
        assertEquals(0, ticketService.listManagerMessages(OTHER_SUPPORT_TICKET, 0).page());
    }

    @Test
    void shouldRejectCategoryUpdateWhenTicketDoesNotExist() {
        assertThrows(TicketNotFoundException.class, () -> ticketService.updateCategory(
                UUID.randomUUID(), new TicketBodyCategoryDTO(TicketCategory.PAYMENT)));
    }
}
