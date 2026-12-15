package com.branch_master.ecovolt360.project.presentation.controller;

import com.branch_master.ecovolt360.auth.application.dto.AuthenticatedUser;
import com.branch_master.ecovolt360.auth.application.exception.InvalidTokenException;
import com.branch_master.ecovolt360.auth.application.port.TokenVerifier;
import com.branch_master.ecovolt360.auth.domain.entity.Role;
import com.branch_master.ecovolt360.auth.infrastructure.config.SecurityConfiguration;
import com.branch_master.ecovolt360.project.application.service.ProjectIndicatorsService;
import com.branch_master.ecovolt360.project.application.service.ProjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerProjectController.class)
@Import(SecurityConfiguration.class)
class CustomerProjectIndicatorsSecurityTest {

    private static final String MANAGER_TOKEN = "manager-token";
    private static final String SUPPORT_TOKEN = "support-token";
    private static final String INVALID_TOKEN = "invalid-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TokenVerifier tokenVerifier;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private ProjectIndicatorsService projectIndicatorsService;

    private final UUID projectId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(tokenVerifier.verify(MANAGER_TOKEN)).thenReturn(new AuthenticatedUser(UUID.randomUUID(), Role.MANAGER));
        when(tokenVerifier.verify(SUPPORT_TOKEN)).thenReturn(new AuthenticatedUser(UUID.randomUUID(), Role.SUPPORT));
        when(tokenVerifier.verify(INVALID_TOKEN)).thenThrow(new InvalidTokenException());
    }

    @Test
    void shouldReturnUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/projects/{projectId}/indicators", projectId).param("period", "MONTH"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(projectService, projectIndicatorsService);
    }

    @Test
    void shouldReturnUnauthorizedWithInvalidToken() throws Exception {
        mockMvc.perform(get("/projects/{projectId}/indicators", projectId).param("period", "MONTH")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + INVALID_TOKEN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(projectService, projectIndicatorsService);
    }

    @Test
    void shouldReturnForbiddenForSupportAndManager() throws Exception {
        for (String token : List.of(SUPPORT_TOKEN, MANAGER_TOKEN)) {
            mockMvc.perform(get("/projects/{projectId}/indicators", projectId).param("period", "MONTH")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        verifyNoInteractions(projectService, projectIndicatorsService);
    }
}
