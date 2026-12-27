package com.example.analyticsservice.events;

/** Même structure que l'événement publié par ebank-service dans le topic bank-operations. */
public record OperationEvent(Long operationId, String accountId, long customerId, String type,
                             double amount, double balanceAfter, long timestamp) {
}
