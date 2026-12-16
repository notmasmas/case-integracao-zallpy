package com.branch_master.ecovolt360;

import com.branch_master.ecovolt360.auth.application.port.PasswordVerifier;
import com.branch_master.ecovolt360.auth.application.port.TokenIssuer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = {
        "app.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.jwt.expiration-minutes=60"
})
@Testcontainers
public abstract class AbstractIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:latest") {
        @Override
        public void stop() {
            // Um único container para toda a suíte: o contexto Spring é reutilizado
            // entre as classes, então encerrar o banco ao fim de cada classe derruba
            // as próximas. O Ryuk remove o container quando a JVM termina.
        }
    };

    @MockitoBean
    protected PasswordVerifier passwordVerifier;

    @MockitoBean
    protected TokenIssuer tokenIssuer;
}
