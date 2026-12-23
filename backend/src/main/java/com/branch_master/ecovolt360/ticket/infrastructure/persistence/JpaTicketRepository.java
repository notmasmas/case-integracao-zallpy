package com.branch_master.ecovolt360.ticket.infrastructure.persistence;

import com.branch_master.ecovolt360.ticket.application.dto.MetricsDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketFilter;
import com.branch_master.ecovolt360.ticket.domain.entity.Ticket;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketCategory;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;
import com.branch_master.ecovolt360.ticket.domain.repository.TicketRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JpaTicketRepository implements TicketRepository {

    private final SpringDataTicketRepository repository;

    public JpaTicketRepository(SpringDataTicketRepository repository) {
        this.repository = repository;
    }

    @Override
    public Ticket save(Ticket ticket) {
        return repository.save(ticket);
    }

    @Override
    public List<Ticket> findByFilter(TicketFilter filter) {
        Specification<Ticket> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.status() != null) {
                predicates.add(builder.equal(root.get("status"), filter.status()));
            }
            if (filter.unassigned()) {
                predicates.add(builder.isNull(root.get("supportId")));
            } else if (filter.supportId() != null) {
                predicates.add(builder.equal(root.get("supportId"), filter.supportId()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return repository.findAll(specification, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Override
    public Optional<Ticket> findById(UUID ticketId) {
        return repository.findById(ticketId);
    }

    @Override
    public Optional<Ticket> findByIdAndCustomerId(UUID ticketId, UUID customerId) {
        return repository.findByIdAndCustomerId(ticketId, customerId);
    }

    @Override
    public Optional<Ticket> findByIdAndSupportId(UUID ticketId, UUID supportId) {
        return repository.findByIdAndSupportId(ticketId, supportId);
    }

    @Override
    public List<Ticket> findByCustomerId(UUID customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Override
    public List<Ticket> findBySupportId(UUID supportId) {
        return repository.findBySupportIdOrderByCreatedAtDesc(supportId);
    }

    @Override
    public List<Ticket> findVisibleToSupport(UUID supportId) {
        return repository.findVisibleToSupport(supportId);
    }

    @Override
    public Optional<Ticket> findByIdVisibleToSupport(UUID ticketId, UUID supportId) {
        return repository.findByIdVisibleToSupport(ticketId, supportId);
    }

    @Override
    public int updateEvaluation(UUID ticketId, UUID customerId, Integer evaluation, String comment, ZonedDateTime updatedAt) {
        return repository.updateEvaluationAndComment(ticketId, customerId, evaluation, comment, updatedAt);
    }

    @Override
    public int updateStatus(UUID ticketId, TicketStatus status, ZonedDateTime updatedAt, UUID supportId) {
        return repository.updateStatus(ticketId, status, updatedAt, supportId);
    }

    @Override
    public int resumeAfterCustomerReply(UUID ticketId, UUID customerId, ZonedDateTime updatedAt) {
        return repository.resumeAfterCustomerReply(ticketId, customerId, updatedAt);
    }

    @Override
    public int assign(UUID ticketId, UUID supportId, TicketCategory category, ZonedDateTime updatedAt) {
        return repository.assign(
                ticketId,
                supportId,
                category,
                updatedAt,
                TicketStatus.RESOLVED,
                TicketStatus.CLOSED
        );
    }

    @Override
    public int touchUpdatedAt(UUID ticketId, UUID supportId, ZonedDateTime updatedAt) {
        return repository.touchUpdatedAt(
                ticketId,
                supportId,
                updatedAt,
                TicketStatus.RESOLVED,
                TicketStatus.CLOSED
        );
    }

    @Override
    public int updateCategory(UUID ticketId, TicketCategory category, ZonedDateTime updatedAt) {
        return repository.updateCategory(ticketId, category, updatedAt);
    }

    @Override
    public MetricsDTO findMetricsBySupportId(UUID supportId) {
        return repository.findMetricsBySupportId(supportId);
    }
}
