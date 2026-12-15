package com.branch_master.ecovolt360.energy;

import com.branch_master.ecovolt360.energy.application.dto.PvgisHourDTO;
import com.branch_master.ecovolt360.energy.domain.entity.HourlyReading;
import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;
import com.branch_master.ecovolt360.energy.domain.entity.SolarSystem;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.energy.domain.repository.SolarSystemRepository;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

public final class EnergyFixtures {

    public static final UUID FLORIANOPOLIS = UUID.fromString("e0000000-0000-0000-0000-000000000011");
    public static final UUID JOINVILLE = UUID.fromString("e0000000-0000-0000-0000-000000000012");
    public static final UUID PORTO_ALEGRE = UUID.fromString("e0000000-0000-0000-0000-000000000013");
    public static final UUID NEW_INSTALLED = UUID.fromString("e0000000-0000-0000-0000-000000000014");

    private static final Map<UUID, BigDecimal> POWER_KWP = Map.of(
            FLORIANOPOLIS, new BigDecimal("5.00"), JOINVILLE, new BigDecimal("8.00"),
            PORTO_ALEGRE, new BigDecimal("10.00"), NEW_INSTALLED, new BigDecimal("5.00"));

    private EnergyFixtures() {
    }

    public static SolarSystem solarSystem(BigDecimal peakPowerKwp) {
        return new SolarSystem(new BigDecimal("-27.60"), new BigDecimal("-48.55"), peakPowerKwp,
                new BigDecimal("27.0"), new BigDecimal("180.0"), new BigDecimal("14.0"));
    }

    /** Os quatro projetos de demonstração, com potências diferentes (5, 8, 10 e 5 kWp). */
    public static SolarSystemRepository demoProjects() {
        return projectId -> Optional.ofNullable(POWER_KWP.get(projectId)).map(EnergyFixtures::solarSystem);
    }

    public static PvgisHourDTO hour(String time, String powerWatts) {
        return new PvgisHourDTO(time, new BigDecimal(powerWatts));
    }

    /** Repositório em memória com a mesma regra do banco: uma leitura por projeto e hora, duplicadas são ignoradas. */
    public static class InMemoryEnergyReadings implements EnergyReadingRepository {

        private final Map<UUID, Map<Instant, HourlyReading>> store = new HashMap<>();

        @Override
        public boolean existsByProjectId(UUID projectId) {
            return !readingsOf(projectId).isEmpty();
        }

        @Override
        public int saveIgnoringDuplicates(UUID projectId, List<HourlyReading> readings) {
            Map<Instant, HourlyReading> saved = store.computeIfAbsent(projectId, id -> new TreeMap<>());
            int inserted = 0;
            for (HourlyReading reading : readings) {
                if (saved.putIfAbsent(reading.readAt(), reading) == null) {
                    inserted++;
                }
            }
            return inserted;
        }

        @Override
        public ProjectReadingIndicators getIndicators(
                UUID projectId,
                Instant startingAt,
                Instant cutoff,
                String bucketUnit
        ) {
            Map<LocalDateTime, BigDecimal> buckets = new TreeMap<>();
            BigDecimal accumulated = BigDecimal.ZERO;
            Instant lastUpdated = null;
            for (HourlyReading reading : readingsOf(projectId).values()) {
                if (!reading.readAt().isAfter(cutoff)) {
                    accumulated = accumulated.add(reading.energyKwh());
                    if (lastUpdated == null || reading.readAt().isAfter(lastUpdated)) {
                        lastUpdated = reading.readAt();
                    }
                    if (!reading.readAt().isBefore(startingAt)) {
                        LocalDateTime local = reading.readAt().atZone(ZoneId.of("America/Sao_Paulo")).toLocalDateTime();
                        LocalDateTime bucket = switch (bucketUnit) {
                            case "hour" -> local.truncatedTo(ChronoUnit.HOURS);
                            case "day" -> local.toLocalDate().atStartOfDay();
                            case "week" -> local.toLocalDate()
                                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();
                            case "month" -> local.withDayOfMonth(1).toLocalDate().atStartOfDay();
                            default -> throw new IllegalArgumentException("Unidade de agrupamento inválida: " + bucketUnit);
                        };
                        buckets.merge(bucket, reading.energyKwh(), BigDecimal::add);
                    }
                }
            }
            return new ProjectReadingIndicators(
                    !readingsOf(projectId).isEmpty(),
                    lastUpdated,
                    accumulated,
                    buckets.entrySet().stream()
                            .map(entry -> new ProjectReadingIndicators.Bucket(entry.getKey(), entry.getValue()))
                            .toList()
            );
        }

        public Map<Instant, HourlyReading> readingsOf(UUID projectId) {
            return store.getOrDefault(projectId, Map.of());
        }
    }
}
