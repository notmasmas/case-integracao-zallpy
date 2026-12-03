package com.branch_master.ecovolt360.energy.infrastructure.pvgis;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

/** Configuração da integração com o PVGIS (prefixo app.pvgis). Os valores padrão ficam no application.properties. */
@ConfigurationProperties("app.pvgis")
public record PvgisProperties(
        String baseUrl,
        int referenceYear,
        List<Integer> targetYears,
        int maxAttempts,
        Duration initialBackoff,
        Duration connectTimeout,
        Duration readTimeout
) {
}
