package com.branch_master.ecovolt360.energy.infrastructure.persistence;

import com.branch_master.ecovolt360.auth.application.port.PasswordVerifier;
import com.branch_master.ecovolt360.auth.application.port.TokenIssuer;
import com.branch_master.ecovolt360.energy.domain.entity.HourlyReading;
import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static com.branch_master.ecovolt360.energy.EnergyFixtures.NEW_INSTALLED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "spring.flyway.enabled=false")
class JdbcEnergyReadingRepositoryIntegrationTest {

    @Autowired
    private EnergyReadingRepository energyReadingRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private PasswordVerifier passwordVerifier;

    @MockitoBean
    private TokenIssuer tokenIssuer;

    private UUID projectId;

    @BeforeEach
    void createProject() {
        projectId = UUID.randomUUID();
        jdbcTemplate.update("INSERT INTO projects (id, name) VALUES (?, ?)", projectId, "it-energy-" + projectId);
    }

    @AfterEach
    void deleteProject() {
        jdbcTemplate.update("DELETE FROM energy_readings WHERE project_id = ?", projectId);
        jdbcTemplate.update("DELETE FROM projects WHERE id = ?", projectId);
    }

    private static HourlyReading reading(String instant, String kw) {
        return new HourlyReading(Instant.parse(instant), new BigDecimal(kw), new BigDecimal(kw));
    }

    private int count() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM energy_readings WHERE project_id = ?", Integer.class, projectId);
    }

    @Test
    void shouldSaveReadingsAndReturnHowManyAreNew() {
        int saved = energyReadingRepository.saveIgnoringDuplicates(projectId, List.of(
                reading("2026-01-01T00:00:00Z", "0"), reading("2026-01-01T12:00:00Z", "2.5"), reading("2027-01-01T12:00:00Z", "3.1")));

        assertEquals(3, saved);
        assertEquals(3, count());
        assertTrue(energyReadingRepository.existsByProjectId(projectId));
    }

    @Test
    void shouldNotDuplicateReadingsThatAlreadyExist() {
        List<HourlyReading> readings = List.of(reading("2026-01-01T00:00:00Z", "0"), reading("2026-01-01T12:00:00Z", "2.5"));
        energyReadingRepository.saveIgnoringDuplicates(projectId, readings);

        assertEquals(0, energyReadingRepository.saveIgnoringDuplicates(projectId, readings));
        assertEquals(1, energyReadingRepository.saveIgnoringDuplicates(projectId, List.of(
                reading("2026-01-01T12:00:00Z", "2.5"), reading("2026-01-01T13:00:00Z", "2.0"))));
        assertEquals(3, count());
    }

    @Test
    void shouldSaveNothingWhenAnyReadingIsInvalid() {
        List<HourlyReading> readings = List.of(
                reading("2026-01-01T00:00:00Z", "0"), reading("2026-01-01T12:00:00Z", "2.5"), reading("2026-01-01T13:00:00Z", "-1"));

        assertThrows(DataAccessException.class, () -> energyReadingRepository.saveIgnoringDuplicates(projectId, readings));

        assertFalse(energyReadingRepository.existsByProjectId(projectId));
        assertEquals(0, count());
    }

    @Test
    void shouldRejectTwoReadingsForTheSameProjectAndInstant() {
        String insert = "INSERT INTO energy_readings (project_id, read_at, power_kw, energy_kwh) VALUES (?, ?, 1, 1)";
        OffsetDateTime readAt = OffsetDateTime.parse("2026-01-01T12:00:00Z");
        jdbcTemplate.update(insert, projectId, readAt);

        assertThrows(DuplicateKeyException.class, () -> jdbcTemplate.update(insert, projectId, readAt));
    }

    @Test
    void shouldHaveNoReadingsForProjectsThatWereNeverImported() {
        assertFalse(energyReadingRepository.existsByProjectId(projectId));
        assertFalse(energyReadingRepository.existsByProjectId(NEW_INSTALLED));
    }

    @Test
    void shouldAggregateInSaoPauloAndExcludeFutureReadings() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant earlier = now.minusSeconds(7200);
        Instant latest = now.minusSeconds(3600);
        Instant future = now.plusSeconds(86400);
        energyReadingRepository.saveIgnoringDuplicates(projectId, List.of(
                new HourlyReading(earlier, BigDecimal.ONE, new BigDecimal("1.25000")),
                new HourlyReading(latest, BigDecimal.ONE, new BigDecimal("2.50000")),
                new HourlyReading(future, BigDecimal.ONE, new BigDecimal("100.00000"))
        ));

        ProjectReadingIndicators indicators = energyReadingRepository.getIndicators(
                projectId, earlier, now, "hour");

        assertTrue(indicators.hasData());
        assertEquals(latest, indicators.lastUpdatedAt());
        assertEquals(new BigDecimal("3.75000"), indicators.accumulatedKwh());
        assertEquals(new BigDecimal("3.75000"), indicators.series().stream()
                .map(ProjectReadingIndicators.Bucket::kwh)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        assertEquals(2, indicators.series().size());
        assertEquals(earlier.atZone(ZoneId.of("UTC"))
                        .withZoneSameInstant(ZoneId.of("America/Sao_Paulo"))
                        .toLocalDateTime().truncatedTo(ChronoUnit.HOURS),
                indicators.series().getFirst().label());
    }

    @Test
    void shouldReportNoDataWhenOnlyFutureReadingsExist() {
        Instant cutoff = Instant.parse("2026-01-01T12:00:00Z");
        energyReadingRepository.saveIgnoringDuplicates(projectId, List.of(
                new HourlyReading(cutoff.plusSeconds(3600), BigDecimal.ONE, new BigDecimal("100.00000"))
        ));

        ProjectReadingIndicators indicators = energyReadingRepository.getIndicators(
                projectId, cutoff.minusSeconds(86400), cutoff, "hour");

        assertFalse(indicators.hasData());
        assertNull(indicators.lastUpdatedAt());
        assertEquals(BigDecimal.ZERO, indicators.accumulatedKwh());
        assertTrue(indicators.series().isEmpty());
    }
}
