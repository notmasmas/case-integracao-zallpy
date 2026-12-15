package com.branch_master.ecovolt360.energy.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;

/** Geração de um projeto em uma hora. {@code readAt} é o início da hora, em UTC. */
public record HourlyReading(Instant readAt, BigDecimal powerKw, BigDecimal energyKwh) {
}
