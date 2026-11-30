package com.branch_master.ecovolt360.energy.infrastructure.persistence;

import com.branch_master.ecovolt360.auth.application.port.PasswordVerifier;
import com.branch_master.ecovolt360.auth.application.port.TokenIssuer;
import com.branch_master.ecovolt360.energy.domain.entity.SolarSystem;
import com.branch_master.ecovolt360.energy.domain.repository.SolarSystemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.UUID;

import static com.branch_master.ecovolt360.energy.EnergyFixtures.FLORIANOPOLIS;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.JOINVILLE;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.NEW_INSTALLED;
import static com.branch_master.ecovolt360.energy.EnergyFixtures.PORTO_ALEGRE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Depende do schema migrado até a V22 (projetos de demonstração do SCRUM-182). */
@SpringBootTest(properties = "spring.flyway.enabled=false")
class JdbcSolarSystemRepositoryIntegrationTest {

    private static final String TEST_CUSTOMER_ID = "33333333-3333-3333-3333-333333333333";

    @Autowired
    private SolarSystemRepository solarSystemRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private PasswordVerifier passwordVerifier;

    @MockitoBean
    private TokenIssuer tokenIssuer;

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void shouldHaveTheFourDemoProjectsLinkedToTheTestCustomer() {
        int total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM projects WHERE customer_id = ?::uuid AND name LIKE 'Demo%'", Integer.class, TEST_CUSTOMER_ID);

        assertEquals(4, total);
    }

    @Test
    void shouldFindTheSolarSystemOfEachDemoProject() {
        SolarSystem florianopolis = solarSystemRepository.findByProjectId(FLORIANOPOLIS).orElseThrow();
        assertDecimal("-27.60", florianopolis.latitude());
        assertDecimal("-48.55", florianopolis.longitude());
        assertDecimal("5", florianopolis.peakPowerKwp());
        assertDecimal("27", florianopolis.tiltDeg());
        assertDecimal("180", florianopolis.azimuthDeg());
        assertDecimal("14", florianopolis.lossPercent());

        assertDecimal("8", solarSystemRepository.findByProjectId(JOINVILLE).orElseThrow().peakPowerKwp());
        SolarSystem portoAlegre = solarSystemRepository.findByProjectId(PORTO_ALEGRE).orElseThrow();
        assertDecimal("10", portoAlegre.peakPowerKwp());
        assertDecimal("30", portoAlegre.tiltDeg());
        assertTrue(solarSystemRepository.findByProjectId(NEW_INSTALLED).isPresent());
    }

    @Test
    void shouldReturnEmptyForProjectsWithoutSolarDataOrThatDoNotExist() {
        UUID projectWithoutSolarData = UUID.fromString("e0000000-0000-0000-0000-000000000001");

        assertTrue(solarSystemRepository.findByProjectId(projectWithoutSolarData).isEmpty());
        assertTrue(solarSystemRepository.findByProjectId(UUID.randomUUID()).isEmpty());
    }
}
