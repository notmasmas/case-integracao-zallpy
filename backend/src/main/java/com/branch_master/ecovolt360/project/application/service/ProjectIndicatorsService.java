package com.branch_master.ecovolt360.project.application.service;

import com.branch_master.ecovolt360.auth.application.dto.AuthenticatedUser;
import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.project.application.dto.CustomerProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO.EnergyUnit;
import com.branch_master.ecovolt360.project.application.dto.ProjectSummaryDTO;
import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ProjectIndicatorsService {

    private static final ZoneId BRAZIL_TIMEZONE = ZoneId.of("America/Sao_Paulo");
    private static final BigDecimal TARIFF_PER_KWH = new BigDecimal("0.759");
    private static final BigDecimal EMISSION_FACTOR_CO2_KG_KWH = new BigDecimal("0.09");
    private static final BigDecimal TREE_FACTOR_CO2_KG_PER_TREE = new BigDecimal("0.5317");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final int RESPONSE_SCALE = 2;

    private final ProjectService projectService;
    private final EnergyReadingRepository energyReadingRepository;
    private final Clock clock;

    public ProjectIndicatorsService(ProjectService projectService, EnergyReadingRepository energyReadingRepository, Clock clock) {
        this.projectService = projectService;
        this.energyReadingRepository = energyReadingRepository;
        this.clock = clock;
    }

    public ProjectIndicatorsDTO getProjectIndicators(UUID projectId, PeriodFilter periodFilter) {
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(BRAZIL_TIMEZONE));
        return getProjectIndicators(projectId, periodFilter, now);
    }

    private ProjectIndicatorsDTO getProjectIndicators(
            UUID projectId,
            PeriodFilter periodFilter,
            ZonedDateTime now
    ) {
        LocalDateTime windowStart = resolveWindowStart(now, periodFilter);
        LocalDateTime lastBucket = resolveLastBucket(now, windowStart, periodFilter);
        ProjectReadingIndicators indicators = energyReadingRepository.getIndicators(
                projectId,
                windowStart.atZone(BRAZIL_TIMEZONE).toInstant(),
                now.toInstant(),
                databaseBucketUnit(periodFilter)
        );

        if (!indicators.hasData()) {
            return emptyIndicators(projectId, periodFilter);
        }

        Map<LocalDateTime, BigDecimal> buckets = groupIntoBuckets(
                indicators.series(), windowStart, lastBucket, periodFilter);
        ArrayList<ProjectIndicatorsDTO.Series> series = fillSeries(windowStart, lastBucket, periodFilter, buckets);
        // Mesma regra do amountBrl (kWh sem arredondar × tarifa), barra a barra.
        List<ProjectIndicatorsDTO.SavingsSeries> savingsSeries = series.stream()
                .map(point -> new ProjectIndicatorsDTO.SavingsSeries(
                        point.label(),
                        buckets.getOrDefault(point.label(), BigDecimal.ZERO)
                                .multiply(TARIFF_PER_KWH)
                                .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP)))
                .toList();

        // Só o que caiu em alguma barra entra nos totais, para economia e CO2 baterem com o gráfico.
        BigDecimal unroundedPeriodKwh = buckets.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal periodKwh = series.stream()
                .map(ProjectIndicatorsDTO.Series::kwh)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP);
        BigDecimal savingsAmount = unroundedPeriodKwh.multiply(TARIFF_PER_KWH)
                .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP);
        BigDecimal accumulatedSavings = indicators.accumulatedKwh().multiply(TARIFF_PER_KWH)
                .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP);
        BigDecimal co2Avoided = unroundedPeriodKwh.multiply(EMISSION_FACTOR_CO2_KG_KWH)
                .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP);
        if (unroundedPeriodKwh.signum() > 0 && co2Avoided.signum() == 0) {
            co2Avoided = new BigDecimal("0.01");
        }
        BigDecimal treesEquivalent = co2Avoided.divide(TREE_FACTOR_CO2_KG_PER_TREE, RESPONSE_SCALE,
                RoundingMode.HALF_UP);

        return new ProjectIndicatorsDTO(
                projectId,
                periodFilter,
                true,
                indicators.lastUpdatedAt() == null
                        ? null
                        : ZonedDateTime.ofInstant(indicators.lastUpdatedAt(), BRAZIL_TIMEZONE),
                "PVGIS",
                true,
                new ProjectIndicatorsDTO.Energy(periodKwh, energyUnit(periodFilter), series),
                new ProjectIndicatorsDTO.Savings(
                        savingsAmount, accumulatedSavings, TARIFF_PER_KWH, true, savingsSeries),
                new ProjectIndicatorsDTO.Environmental(
                        co2Avoided, treesEquivalent, EMISSION_FACTOR_CO2_KG_KWH, true)
        );
    }

    private ProjectIndicatorsDTO emptyIndicators(UUID projectId, PeriodFilter periodFilter) {
        return new ProjectIndicatorsDTO(
                projectId,
                periodFilter,
                false,
                null,
                "PVGIS",
                true,
                new ProjectIndicatorsDTO.Energy(ZERO, energyUnit(periodFilter), java.util.List.of()),
                new ProjectIndicatorsDTO.Savings(ZERO, ZERO, TARIFF_PER_KWH, true, List.of()),
                new ProjectIndicatorsDTO.Environmental(
                        ZERO, ZERO, EMISSION_FACTOR_CO2_KG_KWH, true)
        );
    }

    /**
     * Início da primeira barra, no horário de Brasília.
     * DAY: exatamente 24h antes do minuto da consulta (ex. 14/12 11h29 → 13/12 11h29).
     * MONTH: 00h de 29 dias atrás, para dar 30 barras diárias contando hoje.
     * WEEK e YEAR: início do primeiro dia/mês da janela, para o primeiro ponto não ficar parcial.
     */
    private LocalDateTime resolveWindowStart(ZonedDateTime now, PeriodFilter periodFilter) {
        LocalDateTime localNow = now.toLocalDateTime();
        return switch (periodFilter) {
            case DAY -> localNow.truncatedTo(ChronoUnit.MINUTES).minusHours(24);
            case WEEK -> localNow.minusWeeks(1).toLocalDate().atStartOfDay();
            case MONTH -> localNow.toLocalDate().minusDays(29).atStartOfDay();
            case YEAR -> localNow.minusYears(1).withDayOfMonth(1).toLocalDate().atStartOfDay();
        };
    }

    /** DAY tem sempre 24 barras; nos demais a última barra é a que contém o instante da consulta (parcial). */
    private LocalDateTime resolveLastBucket(ZonedDateTime now, LocalDateTime windowStart, PeriodFilter periodFilter) {
        return periodFilter == PeriodFilter.DAY
                ? windowStart.plusHours(23)
                : bucketStart(now.toLocalDateTime(), windowStart, periodFilter);
    }

    /**
     * Redistribui os buckets do banco nas barras da série. No DAY o banco agrupa por hora cheia
     * (as leituras são horárias, read_at = início da hora) e cada leitura vai para a barra de 1h,
     * alinhada ao minuto da consulta, em que ela começa. Buckets fora da janela são descartados.
     */
    private Map<LocalDateTime, BigDecimal> groupIntoBuckets(
            List<ProjectReadingIndicators.Bucket> databaseBuckets,
            LocalDateTime windowStart,
            LocalDateTime lastBucket,
            PeriodFilter periodFilter
    ) {
        Map<LocalDateTime, BigDecimal> buckets = new TreeMap<>();
        for (ProjectReadingIndicators.Bucket bucket : databaseBuckets) {
            if (bucket.label().isBefore(windowStart)) {
                continue;
            }
            LocalDateTime key = bucketStart(bucket.label(), windowStart, periodFilter);
            if (!key.isAfter(lastBucket)) {
                buckets.merge(key, bucket.kwh(), BigDecimal::add);
            }
        }
        return buckets;
    }

    private ArrayList<ProjectIndicatorsDTO.Series> fillSeries(
            LocalDateTime windowStart,
            LocalDateTime lastBucket,
            PeriodFilter periodFilter,
            Map<LocalDateTime, BigDecimal> buckets
    ) {
        LocalDateTime cursor = windowStart;
        ArrayList<ProjectIndicatorsDTO.Series> result = new ArrayList<>();

        while (!cursor.isAfter(lastBucket)) {
            BigDecimal kwh = buckets.getOrDefault(cursor, BigDecimal.ZERO)
                    .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP);
            result.add(new ProjectIndicatorsDTO.Series(cursor, kwh));
            cursor = nextBucket(cursor, periodFilter);
        }
        return result;
    }

    private LocalDateTime bucketStart(LocalDateTime dateTime, LocalDateTime windowStart, PeriodFilter periodFilter) {
        return switch (periodFilter) {
            case DAY -> windowStart.plusHours(
                    Math.floorDiv(Duration.between(windowStart, dateTime).toMinutes(), 60));
            case WEEK, MONTH -> dateTime.toLocalDate().atStartOfDay();
            case YEAR -> dateTime.withDayOfMonth(1).toLocalDate().atStartOfDay();
        };
    }

    private LocalDateTime nextBucket(LocalDateTime dateTime, PeriodFilter periodFilter) {
        return switch (periodFilter) {
            case DAY -> dateTime.plusHours(1);
            case WEEK, MONTH -> dateTime.plusDays(1);
            case YEAR -> dateTime.plusMonths(1);
        };
    }

    private String databaseBucketUnit(PeriodFilter periodFilter) {
        return switch (periodFilter) {
            case DAY -> "hour";
            case WEEK, MONTH -> "day";
            case YEAR -> "month";
        };
    }

    private EnergyUnit energyUnit(PeriodFilter periodFilter) {
        return switch (periodFilter) {
            case DAY -> EnergyUnit.HOUR;
            case WEEK, MONTH -> EnergyUnit.DAY;
            case YEAR -> EnergyUnit.MONTH;
        };
    }

    public CustomerProjectIndicatorsDTO getAllProjectIndicators(
            AuthenticatedUser currentUser,
            PeriodFilter periodFilter
    ) {
        List<ProjectSummaryDTO> projects = projectService.listCustomerProjects(currentUser.userId());
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(BRAZIL_TIMEZONE));
        List<ProjectIndicatorsDTO> indicators = projects.stream()
                .map(project -> getProjectIndicators(project.id(), periodFilter, now))
                .toList();
        boolean hasData = indicators.stream().anyMatch(ProjectIndicatorsDTO::hasData);
        ZonedDateTime lastUpdatedAt = indicators.stream()
                .map(ProjectIndicatorsDTO::lastUpdatedAt)
                .filter(java.util.Objects::nonNull)
                .max(Comparator.comparing(ZonedDateTime::toInstant))
                .orElse(null);

        List<CustomerProjectIndicatorsDTO.Series> series = hasData
                ? aggregateSeries(indicators, now, periodFilter)
                : List.of();
        BigDecimal energyKwh = series.stream()
                .map(CustomerProjectIndicatorsDTO.Series::kwh)
                .reduce(ZERO, BigDecimal::add)
                .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP);

        return new CustomerProjectIndicatorsDTO(
                periodFilter,
                hasData,
                lastUpdatedAt,
                "PVGIS",
                true,
                projects.stream()
                        .map(project -> new CustomerProjectIndicatorsDTO.Project(project.id(), project.name()))
                        .toList(),
                new CustomerProjectIndicatorsDTO.Energy(energyKwh, energyUnit(periodFilter), series),
                new ProjectIndicatorsDTO.Savings(
                        sum(indicators.stream().map(result -> result.savings().amountBrl()).toList()),
                        sum(indicators.stream().map(result -> result.savings().accumulatedBrl()).toList()),
                        TARIFF_PER_KWH,
                        true,
                        hasData ? aggregateSavingsSeries(indicators, now, periodFilter) : List.of()
                ),
                new ProjectIndicatorsDTO.Environmental(
                        sum(indicators.stream().map(result -> result.environmental().co2AvoidedKg()).toList()),
                        sum(indicators.stream().map(result -> result.environmental().treesEquivalent()).toList()),
                        EMISSION_FACTOR_CO2_KG_KWH,
                        true
                )
        );
    }

    private List<CustomerProjectIndicatorsDTO.Series> aggregateSeries(
            List<ProjectIndicatorsDTO> indicators,
            ZonedDateTime now,
            PeriodFilter periodFilter
    ) {
        return totalsByLabel(indicators, now, periodFilter, indicator -> indicator.energy().series().stream()
                .collect(Collectors.toMap(ProjectIndicatorsDTO.Series::label, ProjectIndicatorsDTO.Series::kwh)))
                .entrySet().stream()
                .map(entry -> new CustomerProjectIndicatorsDTO.Series(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<ProjectIndicatorsDTO.SavingsSeries> aggregateSavingsSeries(
            List<ProjectIndicatorsDTO> indicators,
            ZonedDateTime now,
            PeriodFilter periodFilter
    ) {
        return totalsByLabel(indicators, now, periodFilter, indicator -> indicator.savings().series().stream()
                .collect(Collectors.toMap(
                        ProjectIndicatorsDTO.SavingsSeries::label, ProjectIndicatorsDTO.SavingsSeries::amountBrl)))
                .entrySet().stream()
                .map(entry -> new ProjectIndicatorsDTO.SavingsSeries(entry.getKey(), entry.getValue()))
                .toList();
    }

    /** Soma, barra a barra da janela, os valores de cada projeto (projeto sem valor na barra conta zero). */
    private Map<LocalDateTime, BigDecimal> totalsByLabel(
            List<ProjectIndicatorsDTO> indicators,
            ZonedDateTime now,
            PeriodFilter periodFilter,
            Function<ProjectIndicatorsDTO, Map<LocalDateTime, BigDecimal>> valuesByLabel
    ) {
        LocalDateTime windowStart = resolveWindowStart(now, periodFilter);
        LocalDateTime lastBucket = resolveLastBucket(now, windowStart, periodFilter);
        List<Map<LocalDateTime, BigDecimal>> projectBuckets = indicators.stream().map(valuesByLabel).toList();

        Map<LocalDateTime, BigDecimal> totals = new LinkedHashMap<>();
        LocalDateTime cursor = windowStart;
        while (!cursor.isAfter(lastBucket)) {
            LocalDateTime label = cursor;
            totals.put(label, sum(projectBuckets.stream()
                    .map(values -> values.getOrDefault(label, ZERO))
                    .toList()));
            cursor = nextBucket(cursor, periodFilter);
        }
        return totals;
    }

    private BigDecimal sum(List<BigDecimal> values) {
        return values.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP);
    }
}
