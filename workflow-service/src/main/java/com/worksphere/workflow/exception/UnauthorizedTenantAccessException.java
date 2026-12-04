package com.worksphere.workflow.exception;

public class UnauthorizedTenantAccessException extends RuntimeException {

    public UnauthorizedTenantAccessException(String message) {
        super(message);
    }
}
