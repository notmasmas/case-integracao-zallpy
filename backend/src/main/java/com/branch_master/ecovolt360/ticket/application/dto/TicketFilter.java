package com.branch_master.ecovolt360.ticket.application.dto;

import com.branch_master.ecovolt360.ticket.application.exception.InvalidTicketFilterException;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;

import java.util.UUID;

/**
 * Filtro da listagem de chamados do gerente. Campos nulos não filtram.
 * {@code unassigned == true} seleciona chamados sem responsável e implica {@code supportId == null}.
 */
public record TicketFilter(TicketStatus status, UUID supportId, boolean unassigned) {

    public static final String UNASSIGNED = "UNASSIGNED";

    public static TicketFilter of(String status, String supportId) {
        TicketStatus parsedStatus = isBlank(status) ? null : parseStatus(status);
        if (isBlank(supportId)) {
            return new TicketFilter(parsedStatus, null, false);
        }
        if (UNASSIGNED.equals(supportId)) {
            return new TicketFilter(parsedStatus, null, true);
        }
        return new TicketFilter(parsedStatus, parseSupportId(supportId), false);
    }

    private static TicketStatus parseStatus(String value) {
        try {
            return TicketStatus.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidTicketFilterException("status");
        }
    }

    private static UUID parseSupportId(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidTicketFilterException("supportId");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
