package com.branch_master.ecovolt360.ticket.infrastructure.persistence;

import com.branch_master.ecovolt360.ticket.application.dto.MetricsDTO;
import com.branch_master.ecovolt360.ticket.domain.entity.Ticket;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketCategory;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataTicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {
    Optional<Ticket> findByIdAndCustomerId(UUID id, UUID customerId);
    Optional<Ticket> findByIdAndSupportId(UUID id, UUID supportId);
    List<Ticket> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<Ticket> findBySupportIdOrderByCreatedAtDesc(UUID supportId);

    @Query("""
            select t from Ticket t
             where t.supportId = :supportId
                or t.supportId is null
             order by t.createdAt desc
            """)
    List<Ticket> findVisibleToSupport(@Param("supportId") UUID supportId);

    @Query("""
            select t from Ticket t
             where t.id = :id
               and (t.supportId = :supportId or t.supportId is null)
            """)
    Optional<Ticket> findByIdVisibleToSupport(@Param("id") UUID id, @Param("supportId") UUID supportId);

    @Modifying(clearAutomatically = true)
    @Query("""
            update Ticket t
               set t.evaluate = :evaluation,
                   t.evaluateComment = :comment,
                   t.isEvaluated = true,
                   t.status = com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus.CLOSED,
                   t.updatedAt = :updatedAt
             where t.id = :id
               and t.customerId = :customerId
               and t.isEvaluated = false
               and t.status in (
                   com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus.RESOLVED,
                   com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus.CLOSED
               )
            """)
    int updateEvaluationAndComment(
            @Param("id") UUID id,
            @Param("customerId") UUID customerId,
            @Param("evaluation") Integer evaluation,
            @Param("comment") String comment,
            @Param("updatedAt") ZonedDateTime updatedAt
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            update Ticket t
               set t.status = :status,
                   t.updatedAt = :updatedAt
             where t.id = :id
               and t.status <> com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus.CLOSED
               and t.supportId = :supportId
            """)
    int updateStatus(
            @Param("id") UUID id,
            @Param("status") TicketStatus status,
            @Param("updatedAt") ZonedDateTime updatedAt,
            @Param("supportId") UUID supportId
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            update Ticket t
               set t.status = com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus.IN_PROGRESS,
                   t.updatedAt = :updatedAt
             where t.id = :id
               and t.customerId = :customerId
               and t.status = com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus.WAITING_CUSTOMER
            """)
    int resumeAfterCustomerReply(
            @Param("id") UUID id,
            @Param("customerId") UUID customerId,
            @Param("updatedAt") ZonedDateTime updatedAt
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            update Ticket t
               set t.supportId = :supportId,
                   t.category = :category,
                   t.updatedAt = :updatedAt
             where t.id = :ticketId
               and (t.supportId is null or t.supportId = :supportId)
               and t.status not in (:resolved, :closed)
            """)
    int assign(
            @Param("ticketId") UUID ticketId,
            @Param("supportId") UUID supportId,
            @Param("category") TicketCategory category,
            @Param("updatedAt") ZonedDateTime updatedAt,
            @Param("resolved") TicketStatus resolved,
            @Param("closed") TicketStatus closed
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            update Ticket t
               set t.updatedAt = :updatedAt
             where t.id = :ticketId
               and t.supportId = :supportId
               and t.status not in (:resolved, :closed)
            """)
    int touchUpdatedAt(
            @Param("ticketId") UUID ticketId,
            @Param("supportId") UUID supportId,
            @Param("updatedAt") ZonedDateTime updatedAt,
            @Param("resolved") TicketStatus resolved,
            @Param("closed") TicketStatus closed
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            update Ticket t
               set t.category = :category,
                   t.updatedAt = :updatedAt
             where t.id = :id
            """)
    int updateCategory(
            @Param("id") UUID id,
            @Param("category") TicketCategory category,
            @Param("updatedAt") ZonedDateTime updatedAt
    );

    @Query(""" 
        select new com.branch_master.ecovolt360.ticket.application.dto.MetricsDTO(
            round(avg(t.evaluate), 1),
            count(t.evaluate),
            sum(case when t.evaluate = 1 then 1 else 0 end),
            sum(case when t.evaluate = 2 then 1 else 0 end),
            sum(case when t.evaluate = 3 then 1 else 0 end),
            sum(case when t.evaluate = 4 then 1 else 0 end),
            sum(case when t.evaluate = 5 then 1 else 0 end),
            coalesce(sum(case when (t.status = com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus.RESOLVED
                                    or t.status = com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus.CLOSED)
                              and t.isEvaluated = false then 1 else 0 end), 0),
            count(t)
          )
          from Ticket t
          where t.supportId = :id
    """)
    MetricsDTO findMetricsBySupportId(@Param("id") UUID supportId);
}
