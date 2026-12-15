package com.branch_master.ecovolt360.ticket.application.dto;

import java.util.UUID;

/**
 * Suporte disponível no filtro do gerente. {@code name} é nulo quando o suporte não tem usuário.
 */
public record SupportOptionDTO(UUID id, String name) {
}
