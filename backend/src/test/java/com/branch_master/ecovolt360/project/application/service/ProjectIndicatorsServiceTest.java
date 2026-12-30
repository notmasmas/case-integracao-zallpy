package com.branch_master.ecovolt360.project.application.service;

import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.dto.CustomerProjectIndicatorsDTO;
import com.branch_master.ecovolt360.auth.application.dto.AuthenticatedUser;
import com.branch_master.ecovolt360.auth.domain.entity.Role;
import com.branch_master.ecovolt360.project.application.dto.ProjectSummaryDTO;
import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;
import com.branch_master.ecovolt360.project.domain.entity.ProjectStatus;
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

    @Mock
    private ProjectService projectService;

    private ProjectIndicatorsService serviceAt(ZonedDateTime now) {
        return new ProjectIndicatorsService(
                projectService, energyReadingRepository, Clock.fixed(now.toInstant(), ZoneId.of("UTC")));
    }

    private static ZonedDateTime saoPaulo(int year, int month, int day, int hour, int minute) {
        return ZonedDateTime.of(year, month, day, hour, minute, 0, 0, SAO_PAULO);
    }

    private static List<LocalDateTime> labels(ProjectIndicatorsDTO result) {
        return result.energy().series().stream().map(ProjectIndicatorsDTO.Series::label).toList();
    }

    private static List<LocalDateTime> dailyLabels(LocalDateTime first, int count) {
        return java.util.stream.IntStream.range(0, count).mapToObj(first::plusDays).toList();
    }

    @Test
    void shouldReturnThirtyDailyBucketsIncludingTodayForMonth() {
        UUID projectId = UUID.randomUUID();
        // Exemplo do MTD: 14/12/2026 às 11h29 → 15/11 00h até agora, 29 dias completos + hoje parcial.
        ZonedDateTime now = saoPaulo(2026, 12, 14, 11, 29);
        LocalDateTime today = LocalDateTime.of(2026, 12, 14, 0, 0);
        Instant lastUpdated = now.toInstant().minusSeconds(3600);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("day")))
                .thenReturn(new ProjectReadingIndicators(
                        true,
                        lastUpdated,
                        new BigDecimal("10.00000"),
                        List.of(new ProjectReadingIndicators.Bucket(today, new BigDecimal("2.34500")))
                ));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.MONTH);

        assertTrue(result.hasData());
        assertEquals(ProjectIndicatorsDTO.EnergyUnit.DAY, result.energy().unit());
        assertEquals(dailyLabels(LocalDateTime.of(2026, 11, 15, 0, 0), 30), labels(result));
        assertEquals(new BigDecimal("2.35"), result.energy().series().getLast().kwh());
        assertEquals(new BigDecimal("2.35"), result.energy().kwh());
        assertEquals(new BigDecimal("1.78"), result.savings().amountBrl());
        assertEquals(new BigDecimal("7.59"), result.savings().accumulatedBrl());
        assertEquals(labels(result), result.savings().series().stream()
                .map(ProjectIndicatorsDTO.SavingsSeries::label).toList());
        // 2,345 kWh × 0,759 = 1,779855 → 1,78 (mesma regra do amountBrl).
        assertEquals(new BigDecimal("1.78"), result.savings().series().getLast().amountBrl());
        assertEquals(new BigDecimal("0.00"), result.savings().series().getFirst().amountBrl());
        assertEquals(new BigDecimal("0.21"), result.environmental().co2AvoidedKg());
        assertNotNull(result.lastUpdatedAt());
        assertEquals(lastUpdated, result.lastUpdatedAt().toInstant());
        assertTrue(result.energy().series().stream().anyMatch(bucket -> bucket.kwh().signum() == 0));
        verify(energyReadingRepository).getIndicators(
                projectId, saoPaulo(2026, 11, 15, 0, 0).toInstant(), now.toInstant(), "day");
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
        assertTrue(result.savings().series().isEmpty());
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
    void shouldReturnTwentyFourHourlyBucketsAlignedToQueryMinuteForDay() {
        UUID projectId = UUID.randomUUID();
        // Exemplo do LTFH: 14/12/2026 às 11h29 → 13/12 11h29 até 14/12 11h29.
        ZonedDateTime now = saoPaulo(2026, 12, 14, 11, 29);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.TEN, List.of(
                        new ProjectReadingIndicators.Bucket(LocalDateTime.of(2026, 12, 13, 12, 0), new BigDecimal("5.00000")),
                        new ProjectReadingIndicators.Bucket(LocalDateTime.of(2026, 12, 14, 11, 0), new BigDecimal("2.00000"))
                )));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.DAY);

        assertEquals(ProjectIndicatorsDTO.EnergyUnit.HOUR, result.energy().unit());
        assertEquals(24, result.energy().series().size());
        assertEquals(LocalDateTime.of(2026, 12, 13, 11, 29), labels(result).getFirst());
        assertEquals(LocalDateTime.of(2026, 12, 14, 10, 29), labels(result).getLast());
        // A leitura das 12h de 13/12 cai na barra 11h29–12h29; a das 11h de 14/12, na barra 10h29–11h29.
        assertEquals(new BigDecimal("5.00"), result.energy().series().getFirst().kwh());
        assertEquals(new BigDecimal("2.00"), result.energy().series().getLast().kwh());
        assertEquals(new BigDecimal("7.00"), result.energy().kwh());
        verify(energyReadingRepository).getIndicators(
                projectId, saoPaulo(2026, 12, 13, 11, 29).toInstant(), now.toInstant(), "hour");
    }

    @Test
    void shouldIgnoreSecondsOfQueryWhenAligningDayBuckets() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = ZonedDateTime.of(2026, 12, 14, 11, 29, 47, 123_000_000, SAO_PAULO);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.ONE, List.of()));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.DAY);

        assertEquals(LocalDateTime.of(2026, 12, 13, 11, 29), labels(result).getFirst());
        assertEquals(LocalDateTime.of(2026, 12, 14, 10, 29), labels(result).getLast());
    }

    @Test
    void shouldLeaveReadingOfHourStartingNowOutOfDayTotals() {
        UUID projectId = UUID.randomUUID();
        // Às 12h00 em ponto a janela é [13/12 12h, 14/12 12h): a leitura das 12h de hoje fica de fora.
        ZonedDateTime now = saoPaulo(2026, 12, 14, 12, 0);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.TEN, List.of(
                        new ProjectReadingIndicators.Bucket(LocalDateTime.of(2026, 12, 13, 12, 0), new BigDecimal("1.00000")),
                        new ProjectReadingIndicators.Bucket(LocalDateTime.of(2026, 12, 14, 12, 0), new BigDecimal("3.00000"))
                )));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.DAY);

        assertEquals(24, result.energy().series().size());
        assertEquals(LocalDateTime.of(2026, 12, 14, 11, 0), labels(result).getLast());
        assertEquals(new BigDecimal("1.00"), result.energy().kwh());
        assertEquals(new BigDecimal("0.76"), result.savings().amountBrl());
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
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("day")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.ONE, List.of()));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.MONTH);

        assertEquals(dailyLabels(LocalDateTime.of(2026, 12, 7, 0, 0), 30), labels(result));
        assertEquals(LocalDateTime.of(2027, 1, 5, 0, 0), labels(result).getLast());
    }

    @Test
    void shouldUseSaoPauloTimeRightAfterMidnightAtYearTurnForDay() {
        UUID projectId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2027, 1, 1, 0, 30);
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant(), BigDecimal.ONE, List.of()));

        ProjectIndicatorsDTO result = serviceAt(now).getProjectIndicators(projectId, PeriodFilter.DAY);

        assertEquals(24, result.energy().series().size());
        assertEquals(LocalDateTime.of(2026, 12, 31, 0, 30), labels(result).getFirst());
        assertEquals(LocalDateTime.of(2026, 12, 31, 23, 30), labels(result).getLast());
        verify(energyReadingRepository).getIndicators(
                projectId, saoPaulo(2026, 12, 31, 0, 30).toInstant(), now.toInstant(), "hour");
    }

    @Test
    void shouldAggregateCustomerProjectsAndIncludeProjectsWithoutReadingsAsZero() {
        UUID userId = UUID.randomUUID();
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        UUID emptyId = UUID.randomUUID();
        ZonedDateTime now = saoPaulo(2026, 12, 14, 11, 29);
        LocalDateTime bucketLabel = LocalDateTime.of(2026, 12, 14, 11, 0);
        LocalDateTime pointLabel = LocalDateTime.of(2026, 12, 14, 10, 29);
        List<ProjectSummaryDTO> projects = List.of(
                new ProjectSummaryDTO(firstId, "Projeto 1", ProjectStatus.INSTALLED, null, null, null, null),
                new ProjectSummaryDTO(secondId, "Projeto 2", ProjectStatus.INSTALLED, null, null, null, null),
                new ProjectSummaryDTO(emptyId, "Projeto sem leitura", ProjectStatus.INSTALLED, null, null, null, null)
        );
        when(projectService.listCustomerProjects(userId)).thenReturn(projects);
        when(energyReadingRepository.getIndicators(eq(firstId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant().minusSeconds(7200),
                        new BigDecimal("4.00000"), List.of(
                        new ProjectReadingIndicators.Bucket(bucketLabel, new BigDecimal("4.00000")))));
        when(energyReadingRepository.getIndicators(eq(secondId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(true, now.toInstant().minusSeconds(3600),
                        new BigDecimal("5.00000"), List.of(
                        new ProjectReadingIndicators.Bucket(bucketLabel, new BigDecimal("5.00000")))));
        when(energyReadingRepository.getIndicators(eq(emptyId), any(Instant.class), any(Instant.class), eq("hour")))
                .thenReturn(new ProjectReadingIndicators(false, null, BigDecimal.ZERO, List.of()));

        CustomerProjectIndicatorsDTO result = serviceAt(now).getAllProjectIndicators(
                new AuthenticatedUser(userId, Role.CUSTOMER), PeriodFilter.DAY);

        assertTrue(result.hasData());
        assertEquals(3, result.projects().size());
        assertEquals(List.of(firstId, secondId, emptyId),
                result.projects().stream().map(CustomerProjectIndicatorsDTO.Project::id).toList());
        assertEquals(List.of("Projeto 1", "Projeto 2", "Projeto sem leitura"),
                result.projects().stream().map(CustomerProjectIndicatorsDTO.Project::name).toList());
        assertEquals(now.toInstant().minusSeconds(3600), result.lastUpdatedAt().toInstant());
        assertEquals(new BigDecimal("9.00"), result.energy().kwh());
        assertEquals(new BigDecimal("6.84"), result.savings().amountBrl());
        assertEquals(new BigDecimal("6.84"), result.savings().accumulatedBrl());
        assertEquals(new BigDecimal("0.81"), result.environmental().co2AvoidedKg());
        assertEquals(new BigDecimal("1.53"), result.environmental().treesEquivalent());
        CustomerProjectIndicatorsDTO.Series point = result.energy().series().stream()
                .filter(item -> item.label().equals(pointLabel))
                .findFirst()
                .orElseThrow();
        assertEquals(new BigDecimal("9.00"), point.kwh());
        // Projeto 1: 4 × 0,759 = 3,04; Projeto 2: 5 × 0,759 = 3,80 (3,795); sem leitura: 0.
        ProjectIndicatorsDTO.SavingsSeries savingsPoint = result.savings().series().stream()
                .filter(item -> item.label().equals(pointLabel))
                .findFirst()
                .orElseThrow();
        assertEquals(new BigDecimal("6.84"), savingsPoint.amountBrl());
        assertEquals(result.energy().series().size(), result.savings().series().size());
        verify(projectService).listCustomerProjects(userId);
    }

    @Test
    void shouldReturnNoDataWhenCustomerHasNoProjects() {
        UUID userId = UUID.randomUUID();
        when(projectService.listCustomerProjects(userId)).thenReturn(List.of());

        CustomerProjectIndicatorsDTO result = serviceAt(saoPaulo(2026, 12, 14, 11, 29))
                .getAllProjectIndicators(new AuthenticatedUser(userId, Role.CUSTOMER), PeriodFilter.MONTH);

        assertFalse(result.hasData());
        assertTrue(result.projects().isEmpty());
        assertTrue(result.energy().series().isEmpty());
        assertEquals(new BigDecimal("0.00"), result.energy().kwh());
        assertNull(result.lastUpdatedAt());
        verifyNoInteractions(energyReadingRepository);
    }

    @Test
    void shouldReturnNoDataWhenCustomerProjectsHaveNoReadings() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        when(projectService.listCustomerProjects(userId)).thenReturn(List.of(
                new ProjectSummaryDTO(projectId, "Projeto vazio", ProjectStatus.INSTALLED, null, null, null, null)
        ));
        when(energyReadingRepository.getIndicators(eq(projectId), any(Instant.class), any(Instant.class), eq("day")))
                .thenReturn(new ProjectReadingIndicators(false, null, BigDecimal.ZERO, List.of()));

        CustomerProjectIndicatorsDTO result = serviceAt(saoPaulo(2026, 12, 14, 11, 29))
                .getAllProjectIndicators(new AuthenticatedUser(userId, Role.CUSTOMER), PeriodFilter.MONTH);

        assertFalse(result.hasData());
        assertEquals(1, result.projects().size());
        assertTrue(result.energy().series().isEmpty());
        assertEquals(new BigDecimal("0.00"), result.energy().kwh());
    }
}
