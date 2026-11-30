package com.branch_master.ecovolt360.energy.infrastructure.importer;

import com.branch_master.ecovolt360.energy.EnergyFixtures.InMemoryEnergyReadings;
import com.branch_master.ecovolt360.energy.application.service.PvgisImportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.branch_master.ecovolt360.energy.EnergyFixtures.FLORIANOPOLIS;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.JOINVILLE;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.NEW_INSTALLED;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.PORTO_ALEGRE;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.demoProjects;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.hour;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PvgisImportRunnerTest {

    private static final String DEMO_IDS = FLORIANOPOLIS + "," + JOINVILLE + "," + PORTO_ALEGRE;

    private InMemoryEnergyReadings readings;
    private AtomicInteger fetchCalls;
    private PvgisImportService importService;

    @BeforeEach
    void setUp() {
        readings = new InMemoryEnergyReadings();
        fetchCalls = new AtomicInteger();
        importService = new PvgisImportService(system -> {
            fetchCalls.incrementAndGet();
            return List.of(hour("20230101:1210", "2500.0"));
        }, demoProjects(), readings, List.of(2026, 2027));
    }

    private PvgisImportRunner runner(boolean enabled, String projectId) {
        return new PvgisImportRunner(importService, null, enabled, DEMO_IDS, projectId, false);
    }

    @Test
    void shouldImportOnlyTheConfiguredDemoProjects() {
        runner(true, "").run(null);

        assertTrue(readings.existsByProjectId(FLORIANOPOLIS));
        assertTrue(readings.existsByProjectId(JOINVILLE));
        assertTrue(readings.existsByProjectId(PORTO_ALEGRE));
        assertFalse(readings.existsByProjectId(NEW_INSTALLED));
    }

    @Test
    void shouldDoNothingWhenImportIsDisabled() {
        runner(false, "").run(null);

        assertEquals(0, fetchCalls.get());
        assertFalse(readings.existsByProjectId(FLORIANOPOLIS));
    }

    @Test
    void shouldSkipProjectsThatAlreadyHaveReadings() {
        runner(true, "").run(null);
        runner(true, "").run(null);

        assertEquals(3, fetchCalls.get());
        assertEquals(2, readings.readingsOf(FLORIANOPOLIS).size());
    }

    @Test
    void shouldImportTheGivenProjectEvenWhenItAlreadyHasReadings() {
        runner(true, "").run(null);

        runner(true, FLORIANOPOLIS.toString()).run(null);

        assertEquals(4, fetchCalls.get());
        assertEquals(2, readings.readingsOf(FLORIANOPOLIS).size());
    }

    @Test
    void shouldOnlyExistInDemoProfile() {
        assertArrayEquals(new String[]{"demo"}, PvgisImportRunner.class.getAnnotation(Profile.class).value());
    }
}
