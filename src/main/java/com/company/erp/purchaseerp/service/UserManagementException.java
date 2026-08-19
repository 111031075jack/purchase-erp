package com.company.erp.purchaseerp.service;

public class UserManagementException extends Exception {

    public UserManagementException(String message) {
        super(message);
    }

    public UserManagementException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}