package com.branch_master.ecovolt360.energy.application.exception;

public class PvgisException extends RuntimeException {

    public PvgisException(String message) {
        super(message);
    }

    public PvgisException(String message, Throwable cause) {
        super(message, cause);
    }
}
