package com.branch_master.ecovolt360.project.presentation.controller;

import com.branch_master.ecovolt360.auth.application.dto.AuthenticatedUser;
import com.branch_master.ecovolt360.auth.application.exception.ForbiddenException;
import com.branch_master.ecovolt360.auth.domain.entity.Role;
import com.branch_master.ecovolt360.auth.presentation.exception.AccessExceptionHandler;
import com.branch_master.ecovolt360.auth.presentation.security.CurrentUserArgumentResolver;
import com.branch_master.ecovolt360.project.application.dto.ProjectAddressDTO;
import com.branch_master.ecovolt360.project.application.dto.CustomerProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.dto.ProjectIndicatorsDTO;
import com.branch_master.ecovolt360.project.application.dto.ProjectSummaryDTO;
import com.branch_master.ecovolt360.project.application.enums.PeriodFilter;
import com.branch_master.ecovolt360.project.application.service.ProjectIndicatorsService;
import com.branch_master.ecovolt360.project.application.service.ProjectService;
import com.branch_master.ecovolt360.project.domain.entity.ProjectStatus;
import com.branch_master.ecovolt360.project.presentation.exception.ProjectExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static com.branch_master.ecovolt360.project.ProjectFixtures.CREATED_AT;
import static com.branch_master.ecovolt360.project.ProjectFixtures.INSTALLATION_DATE;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CustomerProjectControllerTest {

    @Mock
    private ProjectService projectService;

    @Mock
    private ProjectIndicatorsService projectIndicatorsService;

    private MockMvc mockMvc;

    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CustomerProjectController(projectService, projectIndicatorsService))
                .setCustomArgumentResolvers(new CurrentUserArgumentResolver())
                .setControllerAdvice(new AccessExceptionHandler(), new ProjectExceptionHandler())
                .build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAsCustomer() {
        AuthenticatedUser user = new AuthenticatedUser(userId, Role.CUSTOMER);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        user, null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
                )
        );
    }

    @Test
    void shouldReturnCustomerProjectsWithStatusAndInstallationDate() throws Exception {
        authenticateAsCustomer();

        ProjectSummaryDTO installed = new ProjectSummaryDTO(
                UUID.randomUUID(),
                "Solar Residencial Ana",
                ProjectStatus.INSTALLED,
                INSTALLATION_DATE,
                new ProjectAddressDTO("90010-000", "RS", "Porto Alegre", "Centro Histórico",
                        "Rua dos Andradas", "1001", "Apto 302"),
                CREATED_AT,
                CREATED_AT
        );
        ProjectSummaryDTO awaiting = new ProjectSummaryDTO(
                UUID.randomUUID(),
                "Solar Comercial Ana",
                ProjectStatus.AWAITING_INSTALLATION,
                null,
                null,
                CREATED_AT,
                CREATED_AT
        );
        when(projectService.listCustomerProjects(userId)).thenReturn(List.of(installed, awaiting));

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(installed.id().toString()))
                .andExpect(jsonPath("$[0].name").value("Solar Residencial Ana"))
                .andExpect(jsonPath("$[0].status").value("INSTALLED"))
                .andExpect(jsonPath("$[0].installationDate").value(startsWith("2026-06-10T09:00")))
                .andExpect(jsonPath("$[0].address.city").value("Porto Alegre"))
                .andExpect(jsonPath("$[0].address.street").value("Rua dos Andradas"))
                .andExpect(jsonPath("$[1].status").value("AWAITING_INSTALLATION"))
                .andExpect(jsonPath("$[1].installationDate").value(nullValue()))
                .andExpect(jsonPath("$[1].address").value(nullValue()));
    }

    @Test
    void shouldNotExposeInternalOwnershipFields() throws Exception {
        authenticateAsCustomer();

        ProjectSummaryDTO project = new ProjectSummaryDTO(
                UUID.randomUUID(), "Solar Residencial Ana", ProjectStatus.INSTALLED,
                INSTALLATION_DATE, null, CREATED_AT, CREATED_AT
        );
        when(projectService.listCustomerProjects(userId)).thenReturn(List.of(project));

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").doesNotExist())
                .andExpect(jsonPath("$[0].addressId").doesNotExist());
    }

    @Test
    void shouldReturnEmptyListWhenCustomerHasNoProjects() throws Exception {
        authenticateAsCustomer();
        when(projectService.listCustomerProjects(userId)).thenReturn(List.of());

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void shouldPassTheAuthenticatedUserIdToTheService() throws Exception {
        authenticateAsCustomer();
        when(projectService.listCustomerProjects(userId)).thenReturn(List.of());

        mockMvc.perform(get("/projects")).andExpect(status().isOk());

        verify(projectService).listCustomerProjects(userId);
        verifyNoMoreInteractions(projectService);
    }

    @Test
    void shouldReturnForbiddenWhenUserHasNoCustomerRecord() throws Exception {
        authenticateAsCustomer();
        when(projectService.listCustomerProjects(userId)).thenThrow(new ForbiddenException());

        mockMvc.perform(get("/projects"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void shouldReturnUnauthorizedWhenThereIsNoAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/projects"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(projectService);
    }

    @Test
    void shouldAuthorizeProjectBeforeReturningIndicators() throws Exception {
        authenticateAsCustomer();
        UUID projectId = UUID.randomUUID();
        ProjectIndicatorsDTO indicators = new ProjectIndicatorsDTO(
                projectId,
                PeriodFilter.MONTH,
                true,
                ZonedDateTime.now(ZoneId.of("America/Sao_Paulo")),
                "PVGIS",
                true,
                new ProjectIndicatorsDTO.Energy(
                        new BigDecimal("3.00"),
                        ProjectIndicatorsDTO.EnergyUnit.WEEK,
                        List.of(new ProjectIndicatorsDTO.Series(
                                java.time.LocalDateTime.of(2026, 11, 2, 0, 0), new BigDecimal("3.00")))),
                new ProjectIndicatorsDTO.Savings(new BigDecimal("2.28"), new BigDecimal("4.00"),
                        new BigDecimal("0.759"), true,
                        List.of(new ProjectIndicatorsDTO.SavingsSeries(
                                java.time.LocalDateTime.of(2026, 11, 2, 0, 0), new BigDecimal("2.28")))),
                new ProjectIndicatorsDTO.Environmental(new BigDecimal("0.27"), new BigDecimal("0.51"),
                        new BigDecimal("0.09"), true)
        );
        when(projectIndicatorsService.getProjectIndicators(projectId, PeriodFilter.MONTH)).thenReturn(indicators);

        mockMvc.perform(get("/projects/{projectId}/indicators", projectId).param("period", "MONTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("MONTH"))
                .andExpect(jsonPath("$.savings.accumulatedBrl").value(4.00))
                .andExpect(jsonPath("$.savings.series[0].label").value("2026-11-02T00:00:00"))
                .andExpect(jsonPath("$.savings.series[0].amountBrl").value(2.28));

        org.mockito.InOrder order = inOrder(projectService, projectIndicatorsService);
        order.verify(projectService).assertCustomerOwnsProject(userId, projectId);
        order.verify(projectIndicatorsService).getProjectIndicators(projectId, PeriodFilter.MONTH);
    }

    @Test
    void shouldReturnApiErrorForInvalidPeriod() throws Exception {
        authenticateAsCustomer();

        mockMvc.perform(get("/projects/{projectId}/indicators", UUID.randomUUID()).param("period", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors.period").exists());
    }

    @Test
    void shouldAcceptPeriodOnlyInUppercase() throws Exception {
        authenticateAsCustomer();

        mockMvc.perform(get("/projects/{projectId}/indicators", UUID.randomUUID()).param("period", "month"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors.period").value("Valor inválido."));

        verifyNoInteractions(projectService, projectIndicatorsService);
    }

    @Test
    void shouldReturnApiErrorWhenPeriodIsMissing() throws Exception {
        authenticateAsCustomer();

        mockMvc.perform(get("/projects/{projectId}/indicators", UUID.randomUUID()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors.period").value("Parâmetro obrigatório."));

        verifyNoInteractions(projectService, projectIndicatorsService);
    }

    @Test
    void shouldPassAuthenticatedCustomerToAggregateIndicators() throws Exception {
        authenticateAsCustomer();
        UUID projectId = UUID.randomUUID();
        CustomerProjectIndicatorsDTO result = new CustomerProjectIndicatorsDTO(
                PeriodFilter.MONTH,
                true,
                ZonedDateTime.now(ZoneId.of("America/Sao_Paulo")),
                "PVGIS",
                true,
                List.of(new CustomerProjectIndicatorsDTO.Project(projectId, "Solar Residencial Ana")),
                new CustomerProjectIndicatorsDTO.Energy(
                        new BigDecimal("4.00"),
                        ProjectIndicatorsDTO.EnergyUnit.DAY,
                        List.of(new CustomerProjectIndicatorsDTO.Series(
                                java.time.LocalDateTime.of(2026, 11, 2, 0, 0), new BigDecimal("4.00")))),
                new ProjectIndicatorsDTO.Savings(
                        new BigDecimal("3.04"), new BigDecimal("3.04"), new BigDecimal("0.759"), true,
                        List.of(new ProjectIndicatorsDTO.SavingsSeries(
                                java.time.LocalDateTime.of(2026, 11, 2, 0, 0), new BigDecimal("3.04")))),
                new ProjectIndicatorsDTO.Environmental(
                        new BigDecimal("0.36"), new BigDecimal("0.68"), new BigDecimal("0.09"), true)
        );
        when(projectIndicatorsService.getAllProjectIndicators(
                new AuthenticatedUser(userId, Role.CUSTOMER), PeriodFilter.MONTH)).thenReturn(result);

        mockMvc.perform(get("/projects/indicators").param("period", "MONTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasData").value(true))
                .andExpect(jsonPath("$.projects.length()").value(1))
                .andExpect(jsonPath("$.projects[0].id").value(projectId.toString()))
                .andExpect(jsonPath("$.projects[0].name").value("Solar Residencial Ana"))
                .andExpect(jsonPath("$.energy.series[0].kwh").value(4.00))
                .andExpect(jsonPath("$.energy.series[0].projects").doesNotExist())
                .andExpect(jsonPath("$.period").value("MONTH"));

        verify(projectIndicatorsService).getAllProjectIndicators(
                new AuthenticatedUser(userId, Role.CUSTOMER), PeriodFilter.MONTH);
    }

    @Test
    void shouldRejectWeekForAggregateIndicators() throws Exception {
        authenticateAsCustomer();

        mockMvc.perform(get("/projects/indicators").param("period", "WEEK"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors.period").value("Valor inválido."));

        verifyNoInteractions(projectIndicatorsService);
    }
}
