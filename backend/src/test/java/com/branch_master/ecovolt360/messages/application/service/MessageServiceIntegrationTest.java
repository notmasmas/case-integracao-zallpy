package com.branch_master.ecovolt360.messages.application.service;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.auth.domain.entity.Role;
import com.branch_master.ecovolt360.messages.application.dto.MessageBodyDTO;
import com.branch_master.ecovolt360.messages.application.dto.MessageDTO;
import com.branch_master.ecovolt360.messages.domain.repository.MessageRepository;
import com.branch_master.ecovolt360.ticket.application.exception.TicketClosedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketNotAssignedToSupportException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Usuários {@code b1}/{@code b2} e chamados {@code f000...0001}, {@code f000...0005} e {@code f000...0006}
 * vêm de V9 e V12.
 */
@Transactional
class MessageServiceIntegrationTest extends AbstractIntegrationTest {

    private static final UUID CUSTOMER_RESOLVED = UUID.fromString("b1000000-0000-0000-0000-000000000005");
    private static final UUID CUSTOMER_CLOSED = UUID.fromString("b1000000-0000-0000-0000-000000000006");
    private static final UUID SUPPORT_CLOSED = UUID.fromString("b2000000-0000-0000-0000-000000000006");
    private static final UUID SUPPORT_OTHER = UUID.fromString("b2000000-0000-0000-0000-000000000002");
    private static final UUID TICKET_RESOLVED = UUID.fromString("f0000000-0000-0000-0000-000000000005");
    private static final UUID TICKET_CLOSED = UUID.fromString("f0000000-0000-0000-0000-000000000006");
    private static final UUID TICKET_PENDING = UUID.fromString("f0000000-0000-0000-0000-000000000001");
    private static final UUID CUSTOMER_PENDING = UUID.fromString("b1000000-0000-0000-0000-000000000001");
    private static final UUID SUPPORT_PENDING = UUID.fromString("b2000000-0000-0000-0000-000000000001");

    @Autowired
    private MessageService messageService;

    @Autowired
    private MessageRepository messageRepository;

    @Test
    void shouldStoreCustomerMessageOnOpenTicket() {
        MessageDTO saved = messageService.processMessage(
                CUSTOMER_PENDING, Role.CUSTOMER, TICKET_PENDING, new MessageBodyDTO("O app continua zerado"));

        assertEquals("O app continua zerado", saved.content());
        assertTrue(messageRepository.findByTicketId(TICKET_PENDING).stream()
                .anyMatch(message -> message.getId().equals(saved.id())));
    }

    @Test
    void shouldStoreSupportMessageOnAssignedOpenTicket() {
        MessageDTO saved = messageService.processSupportMessage(
                SUPPORT_PENDING, Role.SUPPORT, TICKET_PENDING, new MessageBodyDTO("Vamos verificar o inversor"));

        assertEquals("Vamos verificar o inversor", saved.content());
        assertEquals(SUPPORT_PENDING, saved.senderUserId());
    }

    @Test
    void shouldRejectCustomerMessageOnResolvedTicket() {
        assertThrows(TicketClosedException.class, () -> messageService.processMessage(
                CUSTOMER_RESOLVED,
                Role.CUSTOMER,
                TICKET_RESOLVED,
                new MessageBodyDTO("Ainda preciso de ajuda")
        ));
    }

    @Test
    void shouldRejectCustomerMessageOnClosedTicket() {
        assertThrows(TicketClosedException.class, () -> messageService.processMessage(
                CUSTOMER_CLOSED,
                Role.CUSTOMER,
                TICKET_CLOSED,
                new MessageBodyDTO("Ainda preciso de ajuda")
        ));
    }

    @Test
    void shouldRejectSupportMessageOnClosedTicket() {
        assertThrows(TicketClosedException.class, () -> messageService.processSupportMessage(
                SUPPORT_CLOSED,
                Role.SUPPORT,
                TICKET_CLOSED,
                new MessageBodyDTO("Vou reabrir o chamado")
        ));
    }

    @Test
    void shouldRejectSupportMessageOnTicketAssignedToSomeoneElse() {
        assertThrows(TicketNotAssignedToSupportException.class, () -> messageService.processSupportMessage(
                SUPPORT_OTHER,
                Role.SUPPORT,
                TICKET_PENDING,
                new MessageBodyDTO("Posso assumir?")
        ));
    }
}
