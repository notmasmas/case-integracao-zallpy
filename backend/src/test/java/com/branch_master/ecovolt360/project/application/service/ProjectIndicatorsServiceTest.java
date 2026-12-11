package com.branch_master.ecovolt360.project.application.service;

import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectIndicatorsServiceTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Mock
    private EnergyReadingRepository energyReadingRepository;

    private ProjectIndicatorsService serviceAt(ZonedDateTime now) {
        return new ProjectIndicatorsService(energyReadingRepository, Clock.fixed(now.toInstant(), ZoneId.of("UTC")));
    }

    private static ZonedDateTime saoPaulo(int year, int month, int day, int hour, int minute) {
        return ZonedDateTime.of(year, month, day, hour, minute, 0, 0, SAO_PAULO);
    }

    private static List<LocalDateTime> labels(ProjectIndicatorsDTO result) {
        return result.energy().series().stream().map(ProjectIndicatorsDTO.Series::label).toList();
    }

    @Test
    void shouldReturnWeeklyMonthSeriesWithZeroBucketsAndCalculatedIndicators() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2026, 12, 11, 15, 30);
        LocalDateTime currentWeek = LocalDateTime.of(2026, 12, 7, 0, 0);
        Instant lastUpdated = now.toInstant().minusSeconds(3600);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("week")))
                .thenReturn(new ProjectReadingIndicators(
                        true,
                        lastUpdated,
                        new BigDecimal("10.00000"),
                        List.of(new ProjectReadingIndicators.Bucket(currentWeek, new BigDecimal("2.34500")))
                ));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.MONTH);

        assertTrue(result.hasData());
        assertEquals(new BigDecimal("2.35"), result.energy().kwh());
        assertEquals(ProjectIndicatorsDTO.EnergyUnit.WEEK, result.energy().unit());
        assertEquals(new BigDecimal("1.78"), result.savings().amountBrl());
        assertEquals(new BigDecimal("7.59"), result.savings().accumulatedBrl());
        assertEquals(new BigDecimal("0.21"), result.environmental().co2AvoidedKg());
        assertNotNull(result.lastUpdatedAt());
        assertEquals(lastUpdated, result.lastUpdatedAt().toInstant());
        assertEquals(new BigDecimal("2.35"), result.energy().series().stream()
                .map(ProjectIndicatorsDTO.Series::kwh)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        assertTrue(result.energy().series().stream().anyMatch(bucket -> bucket.kwh().signum() == 0));
        assertEquals(currentWeek, labels(result).getLast());
        verify(energyReadingRepository).getIndicators(
                projectId, saoPaulo(2026, 11, 9, 0, 0).toInstant(), now.toInstant(), "week");
    }

    @Test
    void shouldReturnEmptyMetricsOnlyWhenProjectHasNoReadings() {
        UUID projectId = UUID.randomUUID();
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(false, null, BigDecimal.ZERO, List.of()));

        ProjectIndicatorsDTO result = serviceAt(saoPaulo(2026, 12, 11, 15, 30))
                .getProjectIndicators(projectId, PeriodFilter.DAY);

        assertFalse(result.hasData());
        assertNull(result.lastUpdatedAt());
        assertTrue(result.energy().series().isEmpty());
        assertEquals(new BigDecimal("0.00"), result.energy().kwh());
        assertEquals(new BigDecimal("0.00"), result.savings().amountBrl());
        assertEquals(new BigDecimal("0.00"), result.savings().accumulatedBrl());
        assertEquals(new BigDecimal("0.00"), result.environmental().co2AvoidedKg());
    }

    @Test
    void shouldKeepCo2NonzeroForSmallGeneration() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2026, 12, 11, 15, 30);
        LocalDateTime hour = LocalDateTime.of(2026, 12, 11, 15, 0);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(
                        true,
                        now.toInstant(),
                        new BigDecimal("0.01000"),
                        List.of(new ProjectReadingIndicators.Bucket(hour, new BigDecimal("0.01000")))
                ));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.DAY);

        assertEquals(new BigDecimal("0.01"), result.environmental().co2AvoidedKg());
    }

    @Test
    void shouldReturnHourlySeriesFromMidnightUntilCurrentHourForDay() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2026, 12, 11, 15, 30);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.ONE, List.of()));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.DAY);

        assertEquals(ProjectIndicatorsDTO.EnergyUnit.HOUR, result.energy().unit());
        assertEquals(16, result.energy().series().size());
        assertEquals(LocalDateTime.of(2026, 12, 11, 0, 0), labels(result).getFirst());
        assertEquals(LocalDateTime.of(2026, 12, 11, 15, 0), labels(result).getLast());
        verify(energyReadingRepository).getIndicators(
                projectId, saoPaulo(2026, 12, 11, 0, 0).toInstant(), now.toInstant(), "hour");
    }

    @Test
    void shouldReturnDailySeriesForWeek() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2026, 12, 11, 15, 30);
        LocalDateTime today = LocalDateTime.of(2026, 12, 11, 0, 0);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("day")))
                .thenReturn(new ProjectReadingIndicators(
                        true,
                        now.toInstant(),
                        new BigDecimal("5.00000"),
                        List.of(new ProjectReadingIndicators.Bucket(today, new BigDecimal("5.00000")))
                ));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.WEEK);

        assertEquals(ProjectIndicatorsDTO.EnergyUnit.DAY, result.energy().unit());
        assertEquals(8, result.energy().series().size());
        assertEquals(LocalDateTime.of(2026, 12, 4, 0, 0), labels(result).getFirst());
        assertEquals(today, labels(result).getLast());
        assertEquals(new BigDecimal("5.00"), result.energy().series().getLast().kwh());
        assertEquals(new BigDecimal("5.00"), result.energy().kwh());
        verify(energyReadingRepository).getIndicators(
                projectId, saoPaulo(2026, 12, 4, 0, 0).toInstant(), now.toInstant(), "day");
    }

    @Test
    void shouldReturnMonthlySeriesForYear() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2026, 12, 11, 15, 30);
        LocalDateTime currentMonth = LocalDateTime.of(2026, 12, 1, 0, 0);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("month")))
                .thenReturn(new ProjectReadingIndicators(
                        true,
                        now.toInstant(),
                        new BigDecimal("100.00000"),
                        List.of(new ProjectReadingIndicators.Bucket(currentMonth, new BigDecimal("40.00000")))
                ));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.YEAR);

        assertEquals(ProjectIndicatorsDTO.EnergyUnit.MONTH, result.energy().unit());
        assertEquals(13, result.energy().series().size());
        assertEquals(LocalDateTime.of(2025, 12, 1, 0, 0), labels(result).getFirst());
        assertEquals(currentMonth, labels(result).getLast());
        assertEquals(new BigDecimal("40.00"), result.energy().kwh());
        verify(energyReadingRepository).getIndicators(
                projectId, saoPaulo(2025, 12, 1, 0, 0).toInstant(), now.toInstant(), "month");
    }

    @Test
    void shouldCrossMonthBoundaryInWeekSeries() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2026, 3, 2, 10, 0);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("day")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.ONE, List.of()));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.WEEK);

        assertEquals(List.of(
                LocalDateTime.of(2026, 2, 23, 0, 0),
                LocalDateTime.of(2026, 2, 24, 0, 0),
                LocalDateTime.of(2026, 2, 25, 0, 0),
                LocalDateTime.of(2026, 2, 26, 0, 0),
                LocalDateTime.of(2026, 2, 27, 0, 0),
                LocalDateTime.of(2026, 2, 28, 0, 0),
                LocalDateTime.of(2026, 3, 1, 0, 0),
                LocalDateTime.of(2026, 3, 2, 0, 0)
        ), labels(result));
    }

    @Test
    void shouldCrossYearBoundaryInMonthSeries() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2027, 1, 5, 9, 0);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("week")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.ONE, List.of()));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.MONTH);

        assertEquals(List.of(
                LocalDateTime.of(2026, 11, 30, 0, 0),
                LocalDateTime.of(2026, 12, 7, 0, 0),
                LocalDateTime.of(2026, 12, 14, 0, 0),
                LocalDateTime.of(2026, 12, 21, 0, 0),
                LocalDateTime.of(2026, 12, 28, 0, 0),
                LocalDateTime.of(2027, 1, 4, 0, 0)
        ), labels(result));
    }

    @Test
    void shouldUseSaoPauloDateRightAfterMidnightAtYearTurn() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2027, 1, 1, 0, 30);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.ONE, List.of()));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.DAY);

        assertEquals(List.of(LocalDateTime.of(2027, 1, 1, 0, 0)), labels(result));
        verify(energyReadingRepository).getIndicators(
                projectId, saoPaulo(2027, 1, 1, 0, 0).toInstant(), now.toInstant(), "hour");
    }
}
