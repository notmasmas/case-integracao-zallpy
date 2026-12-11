package com.branch_master.ecovolt360.project.presentation.controller;

import com.branch_master.ecovolt360.auth.application.dto.AuthenticatedUser;
import com.branch_master.ecovolt360.auth.presentation.security.CurrentUser;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.dto.ProjectSummaryDTO;
import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;
import com.branch_master.ecovolt360.project.application.service.ProjectIndicatorsService;
import com.branch_master.ecovolt360.project.application.service.ProjectService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/projects")
public class CustomerProjectController {

    private final ProjectService projectService;
    private final ProjectIndicatorsService projectIndicatorsService;

    public CustomerProjectController(ProjectService projectService, ProjectIndicatorsService projectIndicatorsService) {
        this.projectService = projectService;
        this.projectIndicatorsService = projectIndicatorsService;
    }

    @GetMapping
    public ResponseEntity<List<ProjectSummaryDTO>> listProjects(@CurrentUser AuthenticatedUser currentUser) {
        return ResponseEntity.ok(projectService.listCustomerProjects(currentUser.userId()));
    }

    @GetMapping("/{projectId}/indicators")
    public ResponseEntity<ProjectIndicatorsDTO> getProjectIndicators(
            @CurrentUser AuthenticatedUser currentUser,
            @PathVariable UUID projectId,
            @RequestParam(name="period") PeriodFilter periodFilter) {
        projectService.assertCustomerOwnsProject(currentUser.userId(), projectId);
        return ResponseEntity.ok(projectIndicatorsService.getProjectIndicators(projectId, periodFilter));
    }
}
