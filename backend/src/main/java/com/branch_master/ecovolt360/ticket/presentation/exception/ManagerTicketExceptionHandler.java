package com.branch_master.ecovolt360.ticket.presentation.exception;

import com.branch_master.ecovolt360.auth.presentation.dto.ApiError;
import com.branch_master.ecovolt360.ticket.presentation.controller.ManagerTicketController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

// Escopo temporário: tratamento global de exceções em discussão com o time (D7).
// Fica depois do TicketExceptionHandler (@Order) para só pegar o que ele não trata.
@RestControllerAdvice(assignableTypes = ManagerTicketController.class)
@Order(Ordered.LOWEST_PRECEDENCE)
public class ManagerTicketExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ManagerTicketExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception exception) {
        log.error("Erro inesperado na consulta de chamados do gerente", exception);
        ApiError error = new ApiError("INTERNAL_ERROR", "Erro inesperado. Tente novamente mais tarde.", Map.of());

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
