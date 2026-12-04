package com.branch_master.ecovolt360.ticket.application.dto;

import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;

import java.util.List;

public record TicketFilterOptionsDTO(List<TicketStatus> statuses, List<SupportOptionDTO> supports) {
}
