package com.branch_master.ecovolt360.energy.infrastructure.pvgis;

import com.branch_master.ecovolt360.energy.application.dto.PvgisHourDTO;
import com.branch_master.ecovolt360.energy.application.exception.PvgisException;
import com.branch_master.ecovolt360.energy.application.port.GenerationSeriesProvider;
import com.branch_master.ecovolt360.energy.domain.entity.SolarSystem;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

/** Consulta o endpoint seriescalc do PVGIS (base de radiação ERA5) e devolve a série horária do ano de referência. */
public class PvgisSeriesProvider implements GenerationSeriesProvider {

    private static final String QUERY = "%s?lat=%s&lon=%s&peakpower=%s&loss=%s&angle=%s&aspect=%s"
            + "&pvcalculation=1&raddatabase=PVGIS-ERA5&startyear=%d&endyear=%d&outputformat=json";

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(Outputs outputs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Outputs(List<PvgisHourDTO> hourly) {
    }

    private final PvgisHttpClient httpClient;
    private final PvgisProperties properties;
    private final ObjectMapper objectMapper;

    public PvgisSeriesProvider(PvgisHttpClient httpClient, PvgisProperties properties, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<PvgisHourDTO> fetchHourlySeries(SolarSystem system) {
        int year = properties.referenceYear();
        URI uri = URI.create(QUERY.formatted(
                properties.baseUrl(), plain(system.latitude()), plain(system.longitude()), plain(system.peakPowerKwp()),
                plain(system.lossPercent()), plain(system.tiltDeg()), plain(system.azimuthDeg()), year, year));
        String body = httpClient.get(uri);
        List<PvgisHourDTO> hourly;
        try {
            Response response = objectMapper.readValue(body, Response.class);
            hourly = response.outputs() == null ? null : response.outputs().hourly();
        } catch (RuntimeException e) {
            throw new PvgisException("Resposta do PVGIS em formato inesperado.", e);
        }
        if (hourly == null || hourly.isEmpty() || hourly.stream().anyMatch(h -> h.time() == null || h.power() == null)) {
            throw new PvgisException("Resposta do PVGIS sem série horária válida.");
        }
        return hourly;
    }

    private static String plain(BigDecimal value) {
        return value.toPlainString();
    }
}
