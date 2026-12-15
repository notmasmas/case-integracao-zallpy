package com.branch_master.ecovolt360.support.domain.repository;

import com.branch_master.ecovolt360.support.domain.entity.Support;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupportRepository {
    List<Support> findAll();
    Optional<Support> findById(UUID id);
    Optional<Support> findByUserId(UUID userId);
}
