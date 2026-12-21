package com.example.creditservice.service;

import org.springframework.http.HttpStatus;

/** Erreur métier renvoyée au client avec un statut HTTP précis. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
