package com.branch_master.ecovolt360.energy.infrastructure.config;

import com.branch_master.ecovolt360.energy.application.port.GenerationSeriesProvider;
import com.branch_master.ecovolt360.energy.application.service.PvgisImportService;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.energy.domain.repository.SolarSystemRepository;
import com.branch_master.ecovolt360.energy.infrastructure.pvgis.PvgisHttpClient;
import com.branch_master.ecovolt360.energy.infrastructure.pvgis.PvgisProperties;
import com.branch_master.ecovolt360.energy.infrastructure.pvgis.PvgisSeriesProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableConfigurationProperties(PvgisProperties.class)
public class EnergyConfiguration {

    @Bean
    public GenerationSeriesProvider generationSeriesProvider(PvgisProperties properties, ObjectMapper objectMapper) {
        return new PvgisSeriesProvider(new PvgisHttpClient(properties), properties, objectMapper);
    }

    @Bean
    public PvgisImportService pvgisImportService(
            GenerationSeriesProvider seriesProvider,
            SolarSystemRepository solarSystemRepository,
            EnergyReadingRepository energyReadingRepository,
            PvgisProperties properties
    ) {
        return new PvgisImportService(seriesProvider, solarSystemRepository, energyReadingRepository, properties.targetYears());
    }
}
