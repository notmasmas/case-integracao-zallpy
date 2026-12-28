package com.branch_master.ecovolt360.project.application.exception;

public class UnsupportedAggregatePeriodException extends RuntimeException {
    public UnsupportedAggregatePeriodException() {
        super("O período WEEK não é suportado para indicadores agregados.");
    }
}
