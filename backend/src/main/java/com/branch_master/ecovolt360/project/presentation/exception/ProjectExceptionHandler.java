package com.branch_master.ecovolt360.project.presentation.exception;

import com.branch_master.ecovolt360.auth.presentation.dto.ApiError;
import com.branch_master.ecovolt360.project.application.exception.ProjectNotFoundException;
import com.branch_master.ecovolt360.project.application.exception.UnsupportedAggregatePeriodException;
import com.branch_master.ecovolt360.project.presentation.controller.CustomerProjectController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

@RestControllerAdvice(assignableTypes = CustomerProjectController.class)
public class ProjectExceptionHandler {

    @ExceptionHandler(ProjectNotFoundException.class)
    public ResponseEntity<ApiError> handleProjectNotFound(ProjectNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError("PROJECT_NOT_FOUND", exception.getMessage(), Map.of()));
    }

    @ExceptionHandler(UnsupportedAggregatePeriodException.class)
    public ResponseEntity<ApiError> handleUnsupportedAggregatePeriod(
            UnsupportedAggregatePeriodException exception
    ) {
        return ResponseEntity.badRequest().body(new ApiError(
                "INVALID_REQUEST",
                "Verifique os parâmetros informados.",
                Map.of("period", "Valor inválido.")
        ));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleInvalidParameter(MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.badRequest().body(new ApiError(
                "INVALID_REQUEST",
                "Verifique os parâmetros informados.",
                Map.of(exception.getName(), "Valor inválido.")
        ));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParameter(MissingServletRequestParameterException exception) {
        return ResponseEntity.badRequest().body(new ApiError(
                "INVALID_REQUEST",
                "Verifique os parâmetros informados.",
                Map.of(exception.getParameterName(), "Parâmetro obrigatório.")
        ));
    }
}
