package com.branch_master.ecovolt360;

import com.branch_master.ecovolt360.auth.application.port.PasswordVerifier;
import com.branch_master.ecovolt360.auth.application.port.TokenIssuer;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Contexto de integração em que login e emissão de token são substituídos.
 * Os demais testes de integração usam {@link AbstractIntegrationTest} e os beans reais.
 */
public abstract class AbstractAuthIntegrationTest extends AbstractIntegrationTest {

    @MockitoBean
    protected PasswordVerifier passwordVerifier;

    @MockitoBean
    protected TokenIssuer tokenIssuer;
}
