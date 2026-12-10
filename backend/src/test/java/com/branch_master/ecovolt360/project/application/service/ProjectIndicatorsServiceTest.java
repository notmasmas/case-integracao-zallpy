package com.branch_master.ecovolt360.project.application.service;

import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectIndicatorsServiceTest {

    @Mock
    private EnergyReadingRepository energyReadingRepository;

    private ProjectIndicatorsService service;

    @BeforeEach
    void setUp() {
        service = new ProjectIndicatorsService(energyReadingRepository);
    }

    @Test
    void shouldReturnWeeklyMonthSeriesWithZeroBucketsAndCalculatedIndicators() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));
        LocalDateTime currentWeek = now.toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay();
        Instant lastUpdated = now.toInstant().minusSeconds(3600);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("week")))
                .thenReturn(new ProjectReadingIndicators(
                        true,
                        lastUpdated,
                        new BigDecimal("10.00000"),
                        List.of(new ProjectReadingIndicators.Bucket(currentWeek, new BigDecimal("2.34500")))
                ));

        ProjectIndicatorsDTO result = service.getProjectIndicators(projectId, PeriodFilter.MONTH);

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
        verify(energyReadingRepository).getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("week"));
    }

    @Test
    void shouldReturnEmptyMetricsOnlyWhenProjectHasNoReadings() {
        UUID projectId = UUID.randomUUID();
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(false, null, BigDecimal.ZERO, List.of()));

        ProjectIndicatorsDTO result = service.getProjectIndicators(projectId, PeriodFilter.DAY);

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
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));
        LocalDateTime hour = now.toLocalDate().atStartOfDay().plusHours(now.getHour());
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(
                        true,
                        now.toInstant(),
                        new BigDecimal("0.01000"),
                        List.of(new ProjectReadingIndicators.Bucket(hour, new BigDecimal("0.01000")))
                ));

        ProjectIndicatorsDTO result = service.getProjectIndicators(projectId, PeriodFilter.DAY);

        assertEquals(new BigDecimal("0.01"), result.environmental().co2AvoidedKg());
    }
}
