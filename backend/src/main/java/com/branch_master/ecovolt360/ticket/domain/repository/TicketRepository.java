package com.branch_master.ecovolt360.ticket.domain.repository;

import com.branch_master.ecovolt360.ticket.application.dto.MetricsDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketFilter;
import com.branch_master.ecovolt360.ticket.domain.entity.Ticket;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketCategory;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository {
    Ticket save(Ticket ticket);
    Optional<Ticket> findById(UUID ticketId);
    List<Ticket> findByFilter(TicketFilter filter);
    Optional<Ticket> findByIdAndCustomerId(UUID ticketId, UUID customerId);
    Optional<Ticket> findByIdAndSupportId(UUID ticketId, UUID supportId);
    List<Ticket> findByCustomerId(UUID customerId);
    List<Ticket> findBySupportId(UUID supportId);
    // Visível ao suporte: chamado atribuído a ele ou sem responsável.
    List<Ticket> findVisibleToSupport(UUID supportId);
    Optional<Ticket> findByIdVisibleToSupport(UUID ticketId, UUID supportId);
    int updateEvaluation(UUID ticketId, UUID customerId, Integer evaluation, String comment, ZonedDateTime updatedAt);
    int updateStatus(UUID ticketId, TicketStatus status, ZonedDateTime updatedAt, UUID supportId);
    int resumeAfterCustomerReply(UUID ticketId, UUID customerId, ZonedDateTime updatedAt);
    int assign(UUID ticketId, UUID supportId, TicketCategory category, ZonedDateTime updatedAt);
    int touchUpdatedAt(UUID ticketId, UUID supportId, ZonedDateTime updatedAt);
    int updateCategory(UUID ticketId, TicketCategory category, ZonedDateTime updatedAt);
    MetricsDTO findMetricsBySupportId(UUID supportId);
}
