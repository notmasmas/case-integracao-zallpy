package com.branch_master.ecovolt360.ticket.application.dto;

import com.branch_master.ecovolt360.ticket.application.exception.InvalidTicketFilterException;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TicketFilterTest {

    @Test
    void shouldNotFilterWhenNoParametersAreGiven() {
        assertEquals(new TicketFilter(null, null, false), TicketFilter.of(null, null));
        assertEquals(new TicketFilter(null, null, false), TicketFilter.of(" ", ""));
    }

    @Test
    void shouldMarkUnassignedWhenSupportIdIsReservedValue() {
        assertEquals(new TicketFilter(null, null, true), TicketFilter.of(null, "UNASSIGNED"));
    }

    @Test
    void shouldCombineStatusAndSupport() {
        UUID id = UUID.randomUUID();

        assertEquals(new TicketFilter(TicketStatus.PENDING, id, false), TicketFilter.of("PENDING", id.toString()));
    }

    @Test
    void shouldRejectInvalidStatus() {
        InvalidTicketFilterException exception =
                assertThrows(InvalidTicketFilterException.class, () -> TicketFilter.of("pending", null));

        assertEquals("status", exception.field());
    }

    @Test
    void shouldRejectInvalidSupportId() {
        InvalidTicketFilterException exception =
                assertThrows(InvalidTicketFilterException.class, () -> TicketFilter.of(null, "abc"));

        assertEquals("supportId", exception.field());
    }

    @Test
    void shouldRejectLowercaseUnassigned() {
        InvalidTicketFilterException exception =
                assertThrows(InvalidTicketFilterException.class, () -> TicketFilter.of(null, "unassigned"));

        assertEquals("supportId", exception.field());
    }
}
