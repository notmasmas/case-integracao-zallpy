package com.branch_master.ecovolt360.ticket.application.service;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.ticket.application.dto.MetricsDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tiago Suporte ({@code b2000000-...0010}) e a avaliação nota 5 do chamado dele vêm de V9 e V12.
 * {@code b1000000-...0001} é cliente: o segundo teste usa esse id para recusar a consulta.
 */
@Transactional
class ScoreServiceIntegrationTest extends AbstractIntegrationTest {

    private static final UUID SUPPORT_WITH_EVALUATION = UUID.fromString("b2000000-0000-0000-0000-000000000010");
    private static final UUID CUSTOMER = UUID.fromString("b1000000-0000-0000-0000-000000000001");

    @Autowired
    private ScoreService scoreService;

    @Test
    void shouldCalculateMetricsFromTheSupportsEvaluations() {
        MetricsDTO metrics = scoreService.calculateMetrics(SUPPORT_WITH_EVALUATION);

        assertTrue(metrics.totalTickets() >= 1);
        assertTrue(metrics.totalFive() >= 1);
        assertEquals(5.0, metrics.scoreAverage());
    }

    @Test
    void shouldRejectMetricsWhenUserIsNotSupport() {
        assertThrows(IllegalArgumentException.class, () -> scoreService.calculateMetrics(CUSTOMER));
    }
}
