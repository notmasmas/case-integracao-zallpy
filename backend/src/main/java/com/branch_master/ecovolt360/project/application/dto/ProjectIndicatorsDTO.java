package com.branch_master.ecovolt360.project.application.dto;

import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public record ProjectIndicatorsDTO(
        UUID projectId,
        @JsonProperty("period") PeriodFilter periodFilter,
        boolean hasData,
        ZonedDateTime lastUpdatedAt,
        String source,
        boolean simulated,
        Energy energy,
        Savings savings,
        Environmental environmental
) {
    public record Series(
            LocalDateTime label,
            BigDecimal kwh
    ) {}

    public record Energy(
            BigDecimal kwh,
            EnergyUnit unit,
            List<Series> series
    ) {}

    public record Savings(
            BigDecimal amountBrl,
            BigDecimal accumulatedBrl,
            BigDecimal tariffBrlPerKwh,
            boolean estimated,
            /** Economia de cada barra de energy.series (mesmos labels), em R$. */
            List<SavingsSeries> series
    ) {}

    public record SavingsSeries(
            LocalDateTime label,
            BigDecimal amountBrl
    ) {}

    public record Environmental(
            BigDecimal co2AvoidedKg,
            BigDecimal treesEquivalent,
            BigDecimal emissionFactorKgPerKwh,
            boolean estimated
    ) {}

    public enum EnergyUnit {
        HOUR,
        DAY,
        WEEK,
        MONTH
    }
}
