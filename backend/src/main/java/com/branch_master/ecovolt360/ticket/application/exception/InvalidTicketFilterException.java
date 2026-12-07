package com.branch_master.ecovolt360.ticket.application.exception;

public class InvalidTicketFilterException extends RuntimeException {

    private final String field;

    public InvalidTicketFilterException(String field) {
        super("Valor inválido para o filtro " + field + ".");
        this.field = field;
    }

    public String field() {
        return field;
    }
}
