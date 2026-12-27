package com.example.ebankservice.events;

/** Événement publié dans Kafka après l'enregistrement d'une opération. */
public record OperationEvent(Long operationId, String accountId, long customerId, String type,
                             double amount, double balanceAfter, long timestamp) {
}
