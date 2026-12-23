package com.branch_master.ecovolt360.energy.infrastructure.persistence;

import com.branch_master.ecovolt360.energy.domain.entity.HourlyReading;
import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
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

    @Override
    public ProjectReadingIndicators getIndicators(UUID projectId, Instant startingAt, Instant cutoff, String bucketUnit) {
        String sql = """
            WITH summary AS (
                SELECT COUNT(*) FILTER (WHERE read_at <= ?) > 0 AS has_data,
                       MAX(read_at) FILTER (WHERE read_at <= ?) AS last_updated_at,
                       COALESCE(SUM(energy_kwh) FILTER (WHERE read_at <= ?), 0) AS accumulated_kwh
                FROM energy_readings
                WHERE project_id = ?
            ),
            buckets AS (
                SELECT date_trunc(?, read_at AT TIME ZONE ?) AS bucket,
                       SUM(energy_kwh) AS kwh
                FROM energy_readings
                WHERE project_id = ?
                  AND read_at >= ?
                  AND read_at <= ?
                GROUP BY 1
            )
            SELECT s.has_data, s.last_updated_at, s.accumulated_kwh, b.bucket, b.kwh
            FROM summary s
            LEFT JOIN buckets b ON TRUE
            ORDER BY b.bucket
            """;

        return jdbcTemplate.query(sql, rs -> {
            boolean hasData = false;
            Instant lastUpdatedAt = null;
            java.math.BigDecimal accumulatedKwh = java.math.BigDecimal.ZERO;
            List<ProjectReadingIndicators.Bucket> buckets = new ArrayList<>();

            while (rs.next()) {
                hasData = rs.getBoolean("has_data");
                OffsetDateTime lastUpdated = rs.getObject("last_updated_at", OffsetDateTime.class);
                if (lastUpdated != null) {
                    lastUpdatedAt = lastUpdated.toInstant();
                }
                accumulatedKwh = rs.getBigDecimal("accumulated_kwh");

                LocalDateTime bucket = rs.getObject("bucket", LocalDateTime.class);
                if (bucket != null) {
                    buckets.add(new ProjectReadingIndicators.Bucket(bucket, rs.getBigDecimal("kwh")));
                }
            }

            return new ProjectReadingIndicators(hasData, lastUpdatedAt, accumulatedKwh, buckets);
        }, cutoff.atOffset(ZoneOffset.UTC), cutoff.atOffset(ZoneOffset.UTC),
                cutoff.atOffset(ZoneOffset.UTC), projectId,
                bucketUnit, "America/Sao_Paulo", projectId,
                startingAt.atOffset(ZoneOffset.UTC), cutoff.atOffset(ZoneOffset.UTC));
    }
}
