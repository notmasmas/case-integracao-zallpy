package com.branch_master.ecovolt360.energy.domain.repository;

import com.branch_master.ecovolt360.energy.domain.entity.SolarSystem;

import java.util.Optional;
import java.util.UUID;

public interface SolarSystemRepository {

    /** Vazio se o projeto não existe ou não tem localização e potência completas. */
    Optional<SolarSystem> findByProjectId(UUID projectId);
}
