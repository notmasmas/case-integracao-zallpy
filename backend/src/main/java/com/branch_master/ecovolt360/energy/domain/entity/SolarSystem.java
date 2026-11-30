package com.branch_master.ecovolt360.energy.domain.entity;

import java.math.BigDecimal;

/** Localização e dados do sistema fotovoltaico de um projeto. {@code azimuthDeg} segue o PVGIS (0 = sul, 180 = norte). */
public record SolarSystem(
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal peakPowerKwp,
        BigDecimal tiltDeg,
        BigDecimal azimuthDeg,
        BigDecimal lossPercent
) {
}
