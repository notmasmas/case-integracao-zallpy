package com.branch_master.ecovolt360.energy.application.service;

import com.branch_master.ecovolt360.energy.application.dto.PvgisHourDTO;
import com.branch_master.ecovolt360.energy.application.port.GenerationSeriesProvider;
import com.branch_master.ecovolt360.energy.domain.entity.HourlyReading;
import com.branch_master.ecovolt360.energy.domain.entity.SolarSystem;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.energy.domain.repository.SolarSystemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.Year;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class PvgisImportService {

    private static final Logger log = LoggerFactory.getLogger(PvgisImportService.class);
    private static final DateTimeFormatter PVGIS_TIME = DateTimeFormatter.ofPattern("yyyyMMdd:HHmm");

    private final GenerationSeriesProvider seriesProvider;
    private final SolarSystemRepository solarSystemRepository;
    private final EnergyReadingRepository energyReadingRepository;
    private final List<Integer> targetYears;

    public PvgisImportService(
            GenerationSeriesProvider seriesProvider,
            SolarSystemRepository solarSystemRepository,
            EnergyReadingRepository energyReadingRepository,
            List<Integer> targetYears
    ) {
        this.seriesProvider = seriesProvider;
        this.solarSystemRepository = solarSystemRepository;
        this.energyReadingRepository = energyReadingRepository;
        this.targetYears = targetYears;
    }

    /** Importa vários projetos; a falha de um não impede os demais. Devolve a mensagem de erro de cada projeto que falhou. */
    public Map<UUID, String> importProjects(List<UUID> projectIds, boolean onlyIfEmpty) {
        Map<UUID, String> failures = new LinkedHashMap<>();
        for (UUID projectId : projectIds) {
            try {
                log.info("Projeto {}: {} leituras novas gravadas.", projectId, importProject(projectId, onlyIfEmpty));
            } catch (RuntimeException e) {
                failures.put(projectId, e.getMessage());
                log.error("Projeto {}: importação falhou: {}", projectId, e.getMessage());
            }
        }
        return failures;
    }

    /**
     * Busca a série do PVGIS e grava as leituras dos anos de destino. A busca na rede acontece antes de qualquer
     * gravação, então uma falha do PVGIS não deixa leituras parciais. Devolve quantas leituras novas foram gravadas.
     */
    public int importProject(UUID projectId, boolean onlyIfEmpty) {
        if (onlyIfEmpty && energyReadingRepository.existsByProjectId(projectId)) {
            log.info("Projeto {} já possui leituras; ignorado.", projectId);
            return 0;
        }
        SolarSystem system = solarSystemRepository.findByProjectId(projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Projeto " + projectId + " não existe ou não tem localização e potência cadastradas."));
        List<PvgisHourDTO> series = seriesProvider.fetchHourlySeries(system);
        List<HourlyReading> readings = targetYears.stream()
                .flatMap(year -> series.stream().map(hour -> toReading(hour, year)).flatMap(Optional::stream))
                .toList();
        return energyReadingRepository.saveIgnoringDuplicates(projectId, readings);
    }

    private Optional<HourlyReading> toReading(PvgisHourDTO hour, int targetYear) {
        LocalDateTime time = LocalDateTime.parse(hour.time(), PVGIS_TIME).truncatedTo(ChronoUnit.HOURS);
        if (time.getMonth() == Month.FEBRUARY && time.getDayOfMonth() == 29 && !Year.isLeap(targetYear)) {
            return Optional.empty();
        }
        BigDecimal powerKw = hour.power().movePointLeft(3).max(BigDecimal.ZERO);
        // Cada leitura cobre uma hora, então energia (kWh) = potência (kW) x 1 h.
        return Optional.of(new HourlyReading(time.withYear(targetYear).toInstant(ZoneOffset.UTC), powerKw, powerKw));
    }
}
