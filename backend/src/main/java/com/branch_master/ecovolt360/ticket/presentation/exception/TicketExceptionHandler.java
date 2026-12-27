package com.branch_master.ecovolt360.ticket.presentation.exception;

import com.branch_master.ecovolt360.auth.presentation.dto.ApiError;
import com.branch_master.ecovolt360.project.application.exception.ProjectNotFoundException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyAssignedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyClosedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyEvaluatedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketClosedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketNotAssignedToSupportException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketNotEvaluatedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketNotFoundException;
import com.branch_master.ecovolt360.ticket.application.exception.InvalidTicketFilterException;
import com.branch_master.ecovolt360.ticket.presentation.controller.CustomerTicketController;
import com.branch_master.ecovolt360.ticket.presentation.controller.ManagerTicketController;
import com.branch_master.ecovolt360.ticket.presentation.controller.SupportTicketController;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

// Antes do ManagerTicketExceptionHandler, cujo handler de Exception pegaria tudo (D7).
@RestControllerAdvice(assignableTypes = {
        CustomerTicketController.class,
        SupportTicketController.class,
        ManagerTicketController.class
})
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class TicketExceptionHandler {

    private static final String INVALID_VALUE = "Valor inválido.";

    @ExceptionHandler(InvalidTicketFilterException.class)
    public ResponseEntity<ApiError> handleInvalidFilter(InvalidTicketFilterException exception) {
        ApiError error = new ApiError(
                "INVALID_FILTER",
                "Verifique os filtros informados.",
                Map.of(exception.field(), exception.getMessage())
        );

        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return invalidParameters(Map.of(exception.getName(), INVALID_VALUE));
    }

    // Aplicação real: o @Validated da classe valida via AOP e lança ConstraintViolationException.
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException exception) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getConstraintViolations().forEach(violation ->
                fieldErrors.putIfAbsent(lastNodeName(violation.getPropertyPath()), INVALID_VALUE)
        );
        return invalidParameters(fieldErrors);
    }

    // Validação embutida do Spring MVC (controller sem @Validated na classe) lança esta exceção.
    // Hoje os três controllers usam @Validated; o handler garante ApiError se isso mudar.
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleHandlerMethodValidation(HandlerMethodValidationException exception) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getParameterValidationResults().forEach(result -> {
            String name = result.getMethodParameter().getParameterName();
            fieldErrors.putIfAbsent(name == null ? "parameter" : name, INVALID_VALUE);
        });
        return invalidParameters(fieldErrors);
    }

    private ResponseEntity<ApiError> invalidParameters(Map<String, String> fieldErrors) {
        ApiError error = new ApiError("INVALID_PARAMETER", "Verifique os parâmetros informados.", fieldErrors);

        return ResponseEntity.badRequest().body(error);
    }

    private static String lastNodeName(Path path) {
        String name = "parameter";
        for (Path.Node node : path) {
            if (node.getName() != null) {
                name = node.getName();
            }
        }
        return name;
    }

    @ExceptionHandler(TicketNotFoundException.class)
    public ResponseEntity<ApiError> handleTicketNotFound(TicketNotFoundException exception) {
        ApiError error = new ApiError("TICKET_NOT_FOUND", exception.getMessage(), Map.of());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(ProjectNotFoundException.class)
    public ResponseEntity<ApiError> handleProjectNotFound(ProjectNotFoundException exception) {
        ApiError error = new ApiError("PROJECT_NOT_FOUND", exception.getMessage(), Map.of());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(TicketAlreadyClosedException.class)
    public ResponseEntity<ApiError> handleTicketAlreadyClosed(TicketAlreadyClosedException exception) {
        ApiError error = new ApiError("TICKET_ALREADY_CLOSED", exception.getMessage(), Map.of());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(TicketNotEvaluatedException.class)
    public ResponseEntity<ApiError> handleTicketNotEvaluated(TicketNotEvaluatedException exception) {
        ApiError error = new ApiError("TICKET_NOT_EVALUATED", exception.getMessage(), Map.of());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(TicketAlreadyEvaluatedException.class)
    public ResponseEntity<ApiError> handleTicketAlreadyEvaluated(TicketAlreadyEvaluatedException exception) {
        ApiError error = new ApiError("TICKET_ALREADY_EVALUATED", exception.getMessage(), Map.of());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(TicketAlreadyAssignedException.class)
    public ResponseEntity<ApiError> handleTicketAlreadyAssigned(TicketAlreadyAssignedException exception) {
        ApiError error = new ApiError("TICKET_ALREADY_ASSIGNED", exception.getMessage(), Map.of());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(TicketNotAssignedToSupportException.class)
    public ResponseEntity<ApiError> handleTicketNotAssignedToSupport(TicketNotAssignedToSupportException exception) {
        ApiError error = new ApiError("TICKET_NOT_ASSIGNED", exception.getMessage(), Map.of());

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler(TicketClosedException.class)
    public ResponseEntity<ApiError> handleTicketClosed(TicketClosedException exception) {
        ApiError error = new ApiError("TICKET_CLOSED", exception.getMessage(), Map.of());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage())
        );

        ApiError error = new ApiError("VALIDATION_ERROR", "Verifique os campos informados.", fieldErrors);

        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException exception) {
        ApiError error = new ApiError("INVALID_REQUEST_BODY", "Envie um corpo JSON válido com os campos esperados.", Map.of());

        return ResponseEntity.badRequest().body(error);
    }
}
