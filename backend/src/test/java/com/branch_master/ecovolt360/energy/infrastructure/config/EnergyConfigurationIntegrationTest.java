package com.branch_master.ecovolt360.energy.infrastructure.config;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.energy.application.service.PvgisImportService;
import com.branch_master.ecovolt360.energy.infrastructure.importer.PvgisImportRunner;
import com.branch_master.ecovolt360.energy.infrastructure.pvgis.PvgisProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyConfigurationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private PvgisProperties properties;

    @Autowired
    private PvgisImportService importService;

    @Autowired
    private ApplicationContext context;

    @Test
    void shouldLoadThePvgisSettingsFromTheConfiguration() {
        assertEquals("https://re.jrc.ec.europa.eu/api/v5_3/seriescalc", properties.baseUrl());
        assertEquals(2023, properties.referenceYear());
        assertEquals(List.of(2026, 2027), properties.targetYears());
        assertEquals(4, properties.maxAttempts());
        assertEquals(Duration.ofSeconds(2), properties.initialBackoff());
        assertEquals(Duration.ofSeconds(5), properties.connectTimeout());
        assertEquals(Duration.ofSeconds(60), properties.readTimeout());
        assertNotNull(importService);
    }

    @Test
    void shouldNotRegisterTheImportRunnerOutsideTheDemoProfile() {
        assertTrue(context.getBeansOfType(PvgisImportRunner.class).isEmpty());
    }
}
