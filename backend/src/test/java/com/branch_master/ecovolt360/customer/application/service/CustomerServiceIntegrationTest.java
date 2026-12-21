package com.branch_master.ecovolt360.customer.application.service;

import com.branch_master.ecovolt360.AbstractIntegrationTest;
import com.branch_master.ecovolt360.address.application.dto.AddressBodyDTO;
import com.branch_master.ecovolt360.customer.application.dto.CustomerBodyDTO;
import com.branch_master.ecovolt360.customer.application.dto.CustomerDetailsDTO;
import com.branch_master.ecovolt360.customer.application.exception.EmailAlreadyInUseException;
import com.branch_master.ecovolt360.customer.application.exception.FiscalIdAlreadyRegisteredException;
import com.branch_master.ecovolt360.customer.application.exception.FiscalIdNotFoundException;
import com.branch_master.ecovolt360.user.application.dto.UserBodyDTO;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A rejeição de CPF e e-mail já usados lê Ana Souza no seed V9
 * (CPF {@code 11111111101}, {@code ana.souza@email.com}).
 */
@Transactional
class CustomerServiceIntegrationTest extends AbstractIntegrationTest {

    private static final UUID PENDING_USER = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1");

    @Autowired
    private CustomerService customerService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldRegisterCustomerWithAddress() {
        insertUser(PENDING_USER, "99999999999", "pendente@ecovolt.com", "CUSTOMER");

        CustomerDetailsDTO created = customerService.processCustomer(body(
                "Cliente Novo", "novo@ecovolt.com", "Senha123", "99999999999"));
        entityManager.flush();

        assertEquals(PENDING_USER, created.userId());
        UUID addressId = jdbcTemplate.queryForObject(
                "select address_id from users where id = ?", UUID.class, PENDING_USER);
        String email = jdbcTemplate.queryForObject(
                "select email from users where id = ?", String.class, PENDING_USER);
        String password = jdbcTemplate.queryForObject(
                "select password from users where id = ?", String.class, PENDING_USER);
        Integer customers = jdbcTemplate.queryForObject(
                "select count(*) from customers where user_id = ?", Integer.class, PENDING_USER);

        assertNotNull(addressId);
        assertEquals("novo@ecovolt.com", email);
        assertNotEquals("temp", password);
        assertEquals(1, customers);
    }

    @Test
    void shouldRejectUnknownFiscalId() {
        assertThrows(FiscalIdNotFoundException.class, () -> customerService.processCustomer(body(
                "Cliente Novo", "novo@ecovolt.com", "Senha123", "00011122233")));
    }

    @Test
    void shouldRejectFiscalIdThatIsNotACustomerRole() {
        insertUser(PENDING_USER, "88888888888", "suporte.novo@ecovolt.com", "SUPPORT");

        assertThrows(FiscalIdNotFoundException.class, () -> customerService.processCustomer(body(
                "Cliente Novo", "novo@ecovolt.com", "Senha123", "88888888888")));
    }

    @Test
    void shouldRejectFiscalIdAlreadyRegistered() {
        assertThrows(FiscalIdAlreadyRegisteredException.class, () -> customerService.processCustomer(body(
                "Ana Souza", "ana.nova@email.com", "Senha123", "11111111101")));
    }

    @Test
    void shouldRejectEmailAlreadyInUse() {
        insertUser(PENDING_USER, "99999999999", "pendente@ecovolt.com", "CUSTOMER");

        assertThrows(EmailAlreadyInUseException.class, () -> customerService.processCustomer(body(
                "Cliente Novo", "ana.souza@email.com", "Senha123", "99999999999")));
    }

    private void insertUser(UUID id, String fiscalId, String email, String role) {
        jdbcTemplate.update("""
                insert into users (id, name, fiscal_id, email, password, role)
                values (?, 'Pré-cadastro', ?, ?, 'temp', ?)
                """, id, fiscalId, email, role);
    }

    private CustomerBodyDTO body(String name, String email, String password, String fiscalId) {
        return new CustomerBodyDTO(new UserBodyDTO(
                name,
                email,
                password,
                fiscalId,
                new AddressBodyDTO("90010-000", "RS", "Porto Alegre", "Centro", "Rua dos Andradas", "10", null)
        ));
    }
}
