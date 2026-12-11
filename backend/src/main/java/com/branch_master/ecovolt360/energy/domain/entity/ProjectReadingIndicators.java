package com.branch_master.ecovolt360.energy.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public record ProjectReadingIndicators(
        boolean hasData,
        Instant lastUpdatedAt,
        BigDecimal accumulatedKwh,
        List<Bucket> series
) {
    public record Bucket(LocalDateTime label, BigDecimal kwh) {}
}
