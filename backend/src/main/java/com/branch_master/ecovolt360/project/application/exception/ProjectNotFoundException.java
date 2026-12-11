package com.branch_master.ecovolt360.project.application.exception;

public class ProjectNotFoundException extends RuntimeException {
    public ProjectNotFoundException() {
        super("Projeto não encontrado.");
    }
}
