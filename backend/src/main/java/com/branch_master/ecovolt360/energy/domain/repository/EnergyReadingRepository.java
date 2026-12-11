package com.branch_master.ecovolt360.energy.domain.repository;

import com.branch_master.ecovolt360.energy.domain.entity.HourlyReading;
import com.branch_master.ecovolt360.energy.domain.entity.ProjectReadingIndicators;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface EnergyReadingRepository {

    boolean existsByProjectId(UUID projectId);

    /** Grava tudo ou nada. Leituras que já existem para o projeto e a hora são ignoradas. Devolve quantas são novas. */
    int saveIgnoringDuplicates(UUID projectId, List<HourlyReading> readings);

    ProjectReadingIndicators getIndicators(UUID projectId, Instant startingAt, Instant cutoff, String bucketUnit);
}
