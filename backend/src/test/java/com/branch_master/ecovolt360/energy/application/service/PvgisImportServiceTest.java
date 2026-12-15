package com.branch_master.ecovolt360.energy.application.service;

import com.branch_master.ecovolt360.energy.EnergyFixtures.InMemoryEnergyReadings;
import com.branch_master.ecovolt360.energy.application.dto.PvgisHourDTO;
import com.branch_master.ecovolt360.energy.application.exception.PvgisException;
import com.branch_master.ecovolt360.energy.domain.entity.HourlyReading;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static com.branch_master.ecovolt360.energy.EnergyFixtures.FLORIANOPOLIS;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.JOINVILLE;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.PORTO_ALEGRE;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.demoProjects;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.hour;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PvgisImportServiceTest {

    private static final List<PvgisHourDTO> SERIES = List.of(
            hour("20230101:0010", "0.0"), hour("20230101:1210", "2500.0"), hour("20231231:2310", "0.0"));

    private InMemoryEnergyReadings readings;
    private AtomicInteger fetchCalls;

    @BeforeEach
    void setUp() {
        readings = new InMemoryEnergyReadings();
        fetchCalls = new AtomicInteger();
    }

    private PvgisImportService service(List<Integer> targetYears, List<PvgisHourDTO> series) {
        return new PvgisImportService(system -> {
            fetchCalls.incrementAndGet();
            return series;
        }, demoProjects(), readings, targetYears);
    }

    private HourlyReading reading(UUID projectId, String instant) {
        return readings.readingsOf(projectId).get(Instant.parse(instant));
    }

    @Test
    void shouldImportHourlyReadingsForEveryTargetYear() {
        int saved = service(List.of(2026, 2027), SERIES).importProject(FLORIANOPOLIS, true);

        assertEquals(6, saved);
        assertEquals(6, readings.readingsOf(FLORIANOPOLIS).size());
    }

    @Test
    void shouldConvertWattsToKilowattsAndKilowattHours() {
        service(List.of(2026), SERIES).importProject(FLORIANOPOLIS, true);

        HourlyReading noon = reading(FLORIANOPOLIS, "2026-01-01T12:00:00Z");
        assertEquals(0, new BigDecimal("2.5").compareTo(noon.powerKw()));
        assertEquals(0, new BigDecimal("2.5").compareTo(noon.energyKwh()));
    }

    @Test
    void shouldKeepZeroGenerationAtNight() {
        service(List.of(2026), SERIES).importProject(FLORIANOPOLIS, true);

        HourlyReading midnight = reading(FLORIANOPOLIS, "2026-01-01T00:00:00Z");
        assertEquals(0, BigDecimal.ZERO.compareTo(midnight.powerKw()));
        assertEquals(0, BigDecimal.ZERO.compareTo(midnight.energyKwh()));
    }

    @Test
    void shouldKeepMonthDayAndHourWhenMovingToTargetYears() {
        service(List.of(2026, 2027), SERIES).importProject(FLORIANOPOLIS, true);

        Set<Instant> readAt = readings.readingsOf(FLORIANOPOLIS).keySet();
        assertEquals(Set.of(
                Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2026-01-01T12:00:00Z"), Instant.parse("2026-12-31T23:00:00Z"),
                Instant.parse("2027-01-01T00:00:00Z"), Instant.parse("2027-01-01T12:00:00Z"), Instant.parse("2027-12-31T23:00:00Z")),
                readAt);
    }

    @Test
    void shouldSkipFebruary29WhenTargetYearIsNotLeap() {
        List<PvgisHourDTO> leapDay = List.of(hour("20240229:1210", "1000.0"));

        int saved = service(List.of(2026, 2028), leapDay).importProject(FLORIANOPOLIS, true);

        assertEquals(1, saved);
        assertTrue(readings.readingsOf(FLORIANOPOLIS).containsKey(Instant.parse("2028-02-29T12:00:00Z")));
    }

    @Test
    void shouldNotDuplicateReadingsWhenImportingAgain() {
        PvgisImportService service = service(List.of(2026, 2027), SERIES);

        assertEquals(6, service.importProject(FLORIANOPOLIS, true));
        assertEquals(0, service.importProject(FLORIANOPOLIS, true));
        assertEquals(1, fetchCalls.get());
        assertEquals(0, service.importProject(FLORIANOPOLIS, false));
        assertEquals(6, readings.readingsOf(FLORIANOPOLIS).size());
    }

    @Test
    void shouldAddOnlyTheMissingYearWhenTargetYearsGrow() {
        service(List.of(2026), SERIES).importProject(FLORIANOPOLIS, true);

        int saved = service(List.of(2026, 2027), SERIES).importProject(FLORIANOPOLIS, false);

        assertEquals(3, saved);
        assertEquals(6, readings.readingsOf(FLORIANOPOLIS).size());
    }

    @Test
    void shouldSaveNothingWhenPvgisFails() {
        PvgisImportService service = new PvgisImportService(system -> {
            throw new PvgisException("PVGIS indisponível após 4 tentativa(s): HTTP 503");
        }, demoProjects(), readings, List.of(2026, 2027));

        PvgisException error = assertThrows(PvgisException.class, () -> service.importProject(FLORIANOPOLIS, true));

        assertTrue(error.getMessage().contains("PVGIS indisponível"));
        assertFalse(readings.existsByProjectId(FLORIANOPOLIS));
    }

    @Test
    void shouldRejectProjectThatDoesNotExistOrHasNoSolarData() {
        PvgisImportService service = service(List.of(2026), SERIES);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importProject(UUID.randomUUID(), true));

        assertTrue(error.getMessage().contains("não existe"));
        assertEquals(0, fetchCalls.get());
    }

    @Test
    void shouldKeepImportingOtherProjectsWhenOneFails() {
        PvgisImportService service = new PvgisImportService(system -> {
            if (system.peakPowerKwp().compareTo(new BigDecimal("8")) == 0) {
                throw new PvgisException("PVGIS indisponível após 4 tentativa(s): HTTP 503");
            }
            return SERIES;
        }, demoProjects(), readings, List.of(2026));

        Map<UUID, String> failures = service.importProjects(List.of(FLORIANOPOLIS, JOINVILLE, PORTO_ALEGRE), true);

        assertEquals(Set.of(JOINVILLE), failures.keySet());
        assertTrue(failures.get(JOINVILLE).contains("PVGIS indisponível"));
        assertTrue(readings.existsByProjectId(FLORIANOPOLIS));
        assertTrue(readings.existsByProjectId(PORTO_ALEGRE));
        assertFalse(readings.existsByProjectId(JOINVILLE));
    }
}
