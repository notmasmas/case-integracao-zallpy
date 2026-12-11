package com.branch_master.ecovolt360.project.application.service;

import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO.EnergyUnit;
import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

public class ProjectIndicatorsService {

    private static final ZoneId BRAZIL_TIMEZONE = ZoneId.of("America/Sao_Paulo");
    private static final BigDecimal TARIFF_PER_KWH = new BigDecimal("0.759");
    private static final BigDecimal EMISSION_FACTOR_CO2_KG_KWH = new BigDecimal("0.09");
    private static final BigDecimal TREE_FACTOR_CO2_KG_PER_TREE = new BigDecimal("0.5317");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final int RESPONSE_SCALE = 2;

    private final EnergyReadingRepository energyReadingRepository;
    private final Clock clock;

    public ProjectIndicatorsService(EnergyReadingRepository energyReadingRepository, Clock clock) {
        this.energyReadingRepository = energyReadingRepository;
        this.clock = clock;
    }

    public ProjectIndicatorsDTO getProjectIndicators(UUID projectId, PeriodFilter periodFilter) {
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(BRAZIL_TIMEZONE));
        ZonedDateTime startingAt = resolveStartingDate(now, periodFilter);
        ProjectReadingIndicators indicators = energyReadingRepository.getIndicators(
                projectId,
                startingAt.toInstant(),
                now.toInstant(),
                databaseBucketUnit(periodFilter)
        );

        if (!indicators.hasData()) {
            return emptyIndicators(projectId, periodFilter);
        }

        Map<LocalDateTime, BigDecimal> buckets = new TreeMap<>();
        indicators.series().forEach(bucket -> buckets.put(bucket.label(), bucket.kwh()));
        ArrayList<ProjectIndicatorsDTO.Series> series = fillSeries(startingAt, now, periodFilter, buckets);

        BigDecimal unroundedPeriodKwh = indicators.series().stream()
                .map(ProjectReadingIndicators.Bucket::kwh)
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
                new ProjectIndicatorsDTO.Savings(savingsAmount, accumulatedSavings, TARIFF_PER_KWH, true),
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
                new ProjectIndicatorsDTO.Savings(ZERO, ZERO, TARIFF_PER_KWH, true),
                new ProjectIndicatorsDTO.Environmental(
                        ZERO, ZERO, EMISSION_FACTOR_CO2_KG_KWH, true)
        );
    }

    /** A janela começa no início do primeiro bucket, para que o primeiro ponto da série não fique parcial. */
    private ZonedDateTime resolveStartingDate(ZonedDateTime now, PeriodFilter periodFilter) {
        ZonedDateTime windowStart = switch (periodFilter) {
            case DAY -> now;
            case WEEK -> now.minusWeeks(1);
            case MONTH -> now.minusDays(30);
            case YEAR -> now.minusYears(1);
        };
        LocalDateTime firstBucket = periodFilter == PeriodFilter.DAY
                ? windowStart.toLocalDate().atStartOfDay()
                : bucketStart(windowStart.toLocalDateTime(), periodFilter);
        return firstBucket.atZone(BRAZIL_TIMEZONE);
    }

    private ArrayList<ProjectIndicatorsDTO.Series> fillSeries(
            ZonedDateTime startingAt,
            ZonedDateTime now,
            PeriodFilter periodFilter,
            Map<LocalDateTime, BigDecimal> buckets
    ) {
        LocalDateTime cursor = bucketStart(startingAt.toLocalDateTime(), periodFilter);
        LocalDateTime lastBucket = bucketStart(now.toLocalDateTime(), periodFilter);
        ArrayList<ProjectIndicatorsDTO.Series> result = new ArrayList<>();

        while (!cursor.isAfter(lastBucket)) {
            BigDecimal kwh = buckets.getOrDefault(cursor, BigDecimal.ZERO)
                    .setScale(RESPONSE_SCALE, RoundingMode.HALF_UP);
            result.add(new ProjectIndicatorsDTO.Series(cursor, kwh));
            cursor = nextBucket(cursor, periodFilter);
        }
        return result;
    }

    private LocalDateTime bucketStart(LocalDateTime dateTime, PeriodFilter periodFilter) {
        return switch (periodFilter) {
            case DAY -> dateTime.truncatedTo(ChronoUnit.HOURS);
            case WEEK -> dateTime.toLocalDate().atStartOfDay();
            case MONTH -> dateTime.toLocalDate()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .atStartOfDay();
            case YEAR -> dateTime.withDayOfMonth(1).toLocalDate().atStartOfDay();
        };
    }

    private LocalDateTime nextBucket(LocalDateTime dateTime, PeriodFilter periodFilter) {
        return switch (periodFilter) {
            case DAY -> dateTime.plusHours(1);
            case WEEK -> dateTime.plusDays(1);
            case MONTH -> dateTime.plusWeeks(1);
            case YEAR -> dateTime.plusMonths(1);
        };
    }

    private String databaseBucketUnit(PeriodFilter periodFilter) {
        return switch (periodFilter) {
            case DAY -> "hour";
            case WEEK -> "day";
            case MONTH -> "week";
            case YEAR -> "month";
        };
    }

    private EnergyUnit energyUnit(PeriodFilter periodFilter) {
        return switch (periodFilter) {
            case DAY -> EnergyUnit.HOUR;
            case WEEK -> EnergyUnit.DAY;
            case MONTH -> EnergyUnit.WEEK;
            case YEAR -> EnergyUnit.MONTH;
        };
    }
}
