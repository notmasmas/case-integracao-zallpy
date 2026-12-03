package com.branch_master.ecovolt360.energy.infrastructure.persistence;

import com.branch_master.ecovolt360.energy.domain.entity.HourlyReading;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Repository
public class JdbcEnergyReadingRepository implements EnergyReadingRepository {

    private static final String INSERT = """
            INSERT INTO energy_readings (project_id, read_at, power_kw, energy_kwh) VALUES (?, ?, ?, ?)
            ON CONFLICT (project_id, read_at) DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcEnergyReadingRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean existsByProjectId(UUID projectId) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM energy_readings WHERE project_id = ?)", Boolean.class, projectId));
    }

    @Override
    @Transactional
    public int saveIgnoringDuplicates(UUID projectId, List<HourlyReading> readings) {
        int inserted = 0;
        for (int[] batch : jdbcTemplate.batchUpdate(INSERT, readings, 1000, (ps, reading) -> {
            ps.setObject(1, projectId);
            ps.setObject(2, reading.readAt().atOffset(ZoneOffset.UTC));
            ps.setBigDecimal(3, reading.powerKw());
            ps.setBigDecimal(4, reading.energyKwh());
        })) {
            for (int count : batch) {
                inserted += Math.max(count, 0);
            }
        }
        return inserted;
    }
}
