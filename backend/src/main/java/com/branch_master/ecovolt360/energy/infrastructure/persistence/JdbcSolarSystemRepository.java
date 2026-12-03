package com.branch_master.ecovolt360.energy.infrastructure.persistence;

import com.branch_master.ecovolt360.energy.domain.entity.SolarSystem;
import com.branch_master.ecovolt360.energy.domain.repository.SolarSystemRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcSolarSystemRepository implements SolarSystemRepository {

    private static final String SELECT = """
            SELECT latitude, longitude, installed_power_kwp, tilt_deg, azimuth_deg, system_loss_percent
            FROM projects
            WHERE id = ? AND num_nonnulls(latitude, longitude, installed_power_kwp, tilt_deg, azimuth_deg, system_loss_percent) = 6
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcSolarSystemRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<SolarSystem> findByProjectId(UUID projectId) {
        return jdbcTemplate.query(SELECT, (rs, row) -> new SolarSystem(
                rs.getBigDecimal("latitude"), rs.getBigDecimal("longitude"), rs.getBigDecimal("installed_power_kwp"),
                rs.getBigDecimal("tilt_deg"), rs.getBigDecimal("azimuth_deg"), rs.getBigDecimal("system_loss_percent")),
                projectId).stream().findFirst();
    }
}
