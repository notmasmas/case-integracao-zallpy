package com.branch_master.ecovolt360.ticket.presentation.controller;

import com.branch_master.ecovolt360.auth.application.dto.AuthenticatedUser;
import com.branch_master.ecovolt360.auth.application.exception.InvalidTokenException;
import com.branch_master.ecovolt360.auth.application.port.TokenVerifier;
import com.branch_master.ecovolt360.auth.domain.entity.Role;
import com.branch_master.ecovolt360.auth.infrastructure.config.SecurityConfiguration;
import com.branch_master.ecovolt360.ticket.application.service.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ManagerTicketController.class)
@Import(SecurityConfiguration.class)
class ManagerTicketSecurityTest {

    private static final String MANAGER_TOKEN = "manager-token";
    private static final String SUPPORT_TOKEN = "support-token";
    private static final String CUSTOMER_TOKEN = "customer-token";
    private static final String INVALID_TOKEN = "invalid-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TokenVerifier tokenVerifier;

    @MockitoBean
    private TicketService ticketService;

    private final UUID ticketId = UUID.randomUUID();

    private List<String> readRoutes() {
        return List.of(
                "/manager/tickets",
                "/manager/tickets/filter-options",
                "/manager/tickets/" + ticketId,
                "/manager/tickets/" + ticketId + "/messages"
        );
    }

    @BeforeEach
    void setUp() {
        when(tokenVerifier.verify(MANAGER_TOKEN)).thenReturn(new AuthenticatedUser(UUID.randomUUID(), Role.MANAGER));
        when(tokenVerifier.verify(SUPPORT_TOKEN)).thenReturn(new AuthenticatedUser(UUID.randomUUID(), Role.SUPPORT));
        when(tokenVerifier.verify(CUSTOMER_TOKEN)).thenReturn(new AuthenticatedUser(UUID.randomUUID(), Role.CUSTOMER));
        when(tokenVerifier.verify(INVALID_TOKEN)).thenThrow(new InvalidTokenException());
    }

    @Test
    void shouldReturnUnauthorizedWithoutToken() throws Exception {
        for (String route : readRoutes()) {
            mockMvc.perform(get(route))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }

        verifyNoInteractions(ticketService);
    }

    @Test
    void shouldReturnUnauthorizedWithInvalidToken() throws Exception {
        for (String route : readRoutes()) {
            mockMvc.perform(get(route).header(HttpHeaders.AUTHORIZATION, "Bearer " + INVALID_TOKEN))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }

        verifyNoInteractions(ticketService);
    }

    @Test
    void shouldReturnForbiddenForCustomerAndSupport() throws Exception {
        for (String token : List.of(CUSTOMER_TOKEN, SUPPORT_TOKEN)) {
            for (String route : readRoutes()) {
                mockMvc.perform(get(route).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                        .andExpect(status().isForbidden())
                        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
            }
        }

        verifyNoInteractions(ticketService);
    }

    @Test
    void shouldAllowManager() throws Exception {
        for (String route : readRoutes()) {
            mockMvc.perform(get(route).header(HttpHeaders.AUTHORIZATION, "Bearer " + MANAGER_TOKEN))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void shouldNotAllowManagerToSendMessage() throws Exception {
        mockMvc.perform(post("/manager/tickets/{ticketId}/messages", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + MANAGER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"content\": \"Olá\" }"))
                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(ticketService);
    }

    @Test
    void shouldNotExposeAssignRouteToManager() throws Exception {
        mockMvc.perform(patch("/manager/tickets/{ticketId}/assign", ticketId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + MANAGER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"category\": \"EQUIPMENT\" }"))
                .andExpect(status().isNotFound());

        verifyNoInteractions(ticketService);
    }

    @Test
    void shouldRejectNegativePageInRealContext() throws Exception {
        mockMvc.perform(get("/manager/tickets/{ticketId}/messages", ticketId)
                        .param("page", "-1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + MANAGER_TOKEN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(ticketService);
    }

    @Test
    void shouldRejectTicketIdThatIsNotUuidInRealContext() throws Exception {
        mockMvc.perform(get("/manager/tickets/{ticketId}", "abc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + MANAGER_TOKEN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(ticketService);
    }
}
