package com.branch_master.ecovolt360.auth.application.service;

import com.branch_master.ecovolt360.AbstractAuthIntegrationTest;
import com.branch_master.ecovolt360.auth.application.dto.LoginResult;
import com.branch_master.ecovolt360.auth.application.exception.SessionExpiredException;
import com.branch_master.ecovolt360.auth.domain.entity.Role;
import com.branch_master.ecovolt360.auth.domain.entity.User;
import com.branch_master.ecovolt360.auth.domain.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Ana Souza vem de {@code V9__seed-initial-data.sql}
 * ({@code users.id} {@code b1000000-...0001}, {@code ana.souza@email.com}).
 */
@Transactional
class LoginServiceIntegrationTest extends AbstractAuthIntegrationTest {

    private static final String EMAIL = "ana.souza@email.com";
    private static final UUID USER_ID = UUID.fromString("b1000000-0000-0000-0000-000000000001");

    @Autowired
    private LoginService loginService;

    @Autowired
    private SessionActivityService sessionActivityService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void stubPorts() {
        when(passwordVerifier.matches(anyString(), anyString())).thenReturn(true);
        when(tokenIssuer.issue(any(), any(), anyInt())).thenReturn("token-de-teste");
    }

    @Test
    void shouldIssueTokenAndRecordLastActivityOnLogin() {
        Instant previousActivity = Instant.now().minus(Duration.ofMinutes(1));
        setSession(1, previousActivity);

        LoginResult result = loginService.login(EMAIL, "Senha@123");

        assertEquals("token-de-teste", result.accessToken());
        assertEquals(USER_ID, result.userId());
        assertEquals(Role.CUSTOMER, result.role());

        User user = userRepository.findByEmail(EMAIL).orElseThrow();
        assertEquals(1, user.getTokenVersion());
        assertTrue(user.getLastActivityAt().isAfter(previousActivity));
        verify(tokenIssuer).issue(eq(USER_ID), eq(Role.CUSTOMER), eq(1));
    }

    @Test
    void shouldIncrementTokenVersionWhenLoggingInAfterIdleSession() {
        setSession(3, Instant.now().minus(Duration.ofMinutes(16)));

        loginService.login(EMAIL, "Senha@123");

        User user = userRepository.findByEmail(EMAIL).orElseThrow();
        assertEquals(4, user.getTokenVersion());
        verify(tokenIssuer).issue(eq(USER_ID), eq(Role.CUSTOMER), eq(4));
    }

    @Test
    void shouldIncrementTokenVersionOnLogout() {
        setSession(2, Instant.now());

        loginService.logout(USER_ID);

        User user = userRepository.findById(USER_ID).orElseThrow();
        assertEquals(3, user.getTokenVersion());
    }

    @Test
    void shouldRejectActivityWhenSessionIsIdle() {
        setSession(1, Instant.now().minus(Duration.ofMinutes(16)));

        assertThrows(SessionExpiredException.class, () -> sessionActivityService.register(USER_ID));
    }

    private void setSession(int tokenVersion, Instant lastActivityAt) {
        jdbcTemplate.update(
                "update users set token_version = ?, last_activity_at = ? where id = ?",
                tokenVersion,
                Timestamp.from(lastActivityAt),
                USER_ID
        );
        entityManager.flush();
        entityManager.clear();
    }
}
