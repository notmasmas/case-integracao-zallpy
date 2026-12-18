package com.branch_master.ecovolt360.project.application.service;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Projetos do seed V9: {@code e000...0001} (Ana, instalado) recebe a leitura neste teste;
 * {@code e000...0003} (Carla, aguardando instalação) permanece sem leituras.
 */
@Transactional
class ProjectIndicatorsServiceIntegrationTest extends AbstractIntegrationTest {

    private static final UUID PROJECT_WITH_READING = UUID.fromString("e0000000-0000-0000-0000-000000000001");
    private static final UUID PROJECT_WITHOUT_READING = UUID.fromString("e0000000-0000-0000-0000-000000000003");

    @Autowired
    private ProjectIndicatorsService projectIndicatorsService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCalculateIndicatorsFromReadings() {
        jdbcTemplate.update(
                "insert into energy_readings (project_id, read_at, power_kw, energy_kwh) values (?, ?, 10, 10)",
                PROJECT_WITH_READING,
                Timestamp.from(Instant.now())
        );

        ProjectIndicatorsDTO result = projectIndicatorsService.getProjectIndicators(
                PROJECT_WITH_READING, PeriodFilter.DAY);

        assertTrue(result.hasData());
        assertEquals(0, new BigDecimal("10.00").compareTo(result.energy().kwh()));
        assertEquals(0, new BigDecimal("7.59").compareTo(result.savings().amountBrl()));
        assertEquals(0, new BigDecimal("0.90").compareTo(result.environmental().co2AvoidedKg()));
    }

    @Test
    void shouldReturnEmptyIndicatorsWhenProjectHasNoReadings() {
        ProjectIndicatorsDTO result = projectIndicatorsService.getProjectIndicators(
                PROJECT_WITHOUT_READING, PeriodFilter.DAY);

        assertFalse(result.hasData());
        assertEquals(0, BigDecimal.ZERO.setScale(2).compareTo(result.energy().kwh()));
        assertTrue(result.energy().series().isEmpty());
    }
}
