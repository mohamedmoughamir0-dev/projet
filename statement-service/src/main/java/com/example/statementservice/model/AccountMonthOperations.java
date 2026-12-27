package com.example.statementservice.model;

import java.util.List;

/** Élément lu par l'ItemReader : un compte et ses opérations du mois (triées par date). */
public record AccountMonthOperations(String accountId, long customerId, String month, List<OperationDto> operations) {
}
