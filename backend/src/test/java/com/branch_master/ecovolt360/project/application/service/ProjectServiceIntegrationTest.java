package com.branch_master.ecovolt360.project.application.service;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.project.application.dto.ProjectSummaryDTO;
import com.branch_master.ecovolt360.project.application.exception.ProjectNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ana ({@code b100...0001}) e os projetos {@code e000...0001} / {@code e000...0002} vêm de
 * {@code V9__seed-initial-data.sql}.
 */
@Transactional
class ProjectServiceIntegrationTest extends AbstractIntegrationTest {

    private static final UUID ANA = UUID.fromString("b1000000-0000-0000-0000-000000000001");
    private static final UUID ANA_PROJECT = UUID.fromString("e0000000-0000-0000-0000-000000000001");
    private static final UUID BRUNO_PROJECT = UUID.fromString("e0000000-0000-0000-0000-000000000002");

    @Autowired
    private ProjectService projectService;

    @Test
    void shouldListOnlyTheCustomersProjects() {
        List<UUID> projects = projectService.listCustomerProjects(ANA).stream()
                .map(ProjectSummaryDTO::id)
                .toList();

        assertTrue(projects.contains(ANA_PROJECT));
        assertTrue(projects.stream().noneMatch(BRUNO_PROJECT::equals));
    }

    @Test
    void shouldRejectProjectThatBelongsToAnotherCustomer() {
        assertThrows(ProjectNotFoundException.class,
                () -> projectService.assertCustomerOwnsProject(ANA, BRUNO_PROJECT));
    }
}
