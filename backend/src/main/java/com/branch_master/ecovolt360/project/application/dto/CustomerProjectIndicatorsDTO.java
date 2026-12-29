package com.branch_master.ecovolt360.project.application.dto;

import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public record CustomerProjectIndicatorsDTO(
        @JsonProperty("period") PeriodFilter periodFilter,
        boolean hasData,
        ZonedDateTime lastUpdatedAt,
        String source,
        boolean simulated,
        List<Project> projects,
        Energy energy,
        ProjectIndicatorsDTO.Savings savings,
        ProjectIndicatorsDTO.Environmental environmental
) {
    public record Project(UUID id, String name) {}

    public record Series(LocalDateTime label, BigDecimal kwh) {}

    public record Energy(
            BigDecimal kwh,
            ProjectIndicatorsDTO.EnergyUnit unit,
            List<Series> series
    ) {}
}
