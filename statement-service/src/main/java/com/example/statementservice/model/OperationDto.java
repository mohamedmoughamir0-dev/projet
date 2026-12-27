package com.example.statementservice.model;

import java.time.Instant;

/** Opération telle que renvoyée par ebank-service (GET /operations). */
public record OperationDto(Long id, String accountId, long customerId, Instant operationDate, String type,
                           double amount, double balanceAfter, String description) {
}
