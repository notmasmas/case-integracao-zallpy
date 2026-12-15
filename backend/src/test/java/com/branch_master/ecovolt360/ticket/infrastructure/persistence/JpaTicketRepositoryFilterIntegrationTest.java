package com.branch_master.ecovolt360.ticket.infrastructure.persistence;

import com.branch_master.ecovolt360.auth.application.port.PasswordVerifier;
import com.branch_master.ecovolt360.auth.application.port.TokenIssuer;
import com.branch_master.ecovolt360.ticket.application.dto.TicketFilter;
import com.branch_master.ecovolt360.ticket.domain.entity.Ticket;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;
import com.branch_master.ecovolt360.ticket.domain.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@SpringBootTest(properties = "spring.flyway.enabled=false")
@Transactional
class JpaTicketRepositoryFilterIntegrationTest {

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private PasswordVerifier passwordVerifier;

    @MockitoBean
    private TokenIssuer tokenIssuer;

    private UUID supportId;
    private UUID ticketA;
    private UUID ticketB;
    private UUID ticketC;
    private UUID ticketD;
    private List<UUID> inserted;

    @BeforeEach
    void setUp() {
        List<Map<String, Object>> projects = jdbcTemplate.queryForList(
                "select id, customer_id from projects where customer_id is not null limit 1");
        List<UUID> supports = jdbcTemplate.queryForList("select id from support limit 1", UUID.class);
        assumeTrue(!projects.isEmpty() && !supports.isEmpty(), "seed de projetos e suportes ausente");

        UUID projectId = (UUID) projects.getFirst().get("id");
        UUID customerId = (UUID) projects.getFirst().get("customer_id");
        supportId = supports.getFirst();

        LocalDateTime base = LocalDateTime.of(2000, 1, 1, 10, 0);
        ticketA = insertTicket(customerId, projectId, supportId, TicketStatus.PENDING, base.plusMinutes(1));
        ticketB = insertTicket(customerId, projectId, supportId, TicketStatus.IN_PROGRESS, base.plusMinutes(2));
        ticketC = insertTicket(customerId, projectId, null, TicketStatus.IN_PROGRESS, base.plusMinutes(3));
        ticketD = insertTicket(customerId, projectId, null, TicketStatus.PENDING, base.plusMinutes(4));
        inserted = List.of(ticketA, ticketB, ticketC, ticketD);
    }

    @Test
    void shouldReturnAllTicketsNewestFirstWithoutFilter() {
        List<Ticket> result = ticketRepository.findByFilter(new TicketFilter(null, null, false));

        assertEquals(List.of(ticketD, ticketC, ticketB, ticketA), insertedIds(result));
        assertTrue(result.size() >= inserted.size());
    }

    @Test
    void shouldFilterByStatus() {
        assertEquals(List.of(ticketC, ticketB), filter(TicketStatus.IN_PROGRESS, null, false));
    }

    @Test
    void shouldFilterBySupport() {
        assertEquals(List.of(ticketB, ticketA), filter(null, supportId, false));
    }

    @Test
    void shouldFilterUnassigned() {
        assertEquals(List.of(ticketD, ticketC), filter(null, null, true));
    }

    @Test
    void shouldCombineStatusWithUnassigned() {
        assertEquals(List.of(ticketC), filter(TicketStatus.IN_PROGRESS, null, true));
    }

    @Test
    void shouldCombineStatusWithSupport() {
        assertEquals(List.of(ticketA), filter(TicketStatus.PENDING, supportId, false));
    }

    @Test
    void shouldReturnEmptyForUnknownSupport() {
        assertTrue(ticketRepository.findByFilter(new TicketFilter(null, UUID.randomUUID(), false)).isEmpty());
    }

    private List<UUID> filter(TicketStatus status, UUID support, boolean unassigned) {
        return insertedIds(ticketRepository.findByFilter(new TicketFilter(status, support, unassigned)));
    }

    private List<UUID> insertedIds(List<Ticket> tickets) {
        return tickets.stream()
                .map(Ticket::getId)
                .filter(inserted::contains)
                .toList();
    }

    private UUID insertTicket(UUID customerId, UUID projectId, UUID support, TicketStatus status, LocalDateTime createdAt) {
        UUID id = UUID.randomUUID();
        Timestamp timestamp = Timestamp.valueOf(createdAt);
        jdbcTemplate.update("""
                INSERT INTO tickets (
                    id, customer_id, support_id, project_id, title, description,
                    status, is_evaluated, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, false, ?, ?)
                """,
                id, customerId, support, projectId, "Filtro " + status, "Chamado do teste de filtro",
                status.name(), timestamp, timestamp
        );
        return id;
    }
}
