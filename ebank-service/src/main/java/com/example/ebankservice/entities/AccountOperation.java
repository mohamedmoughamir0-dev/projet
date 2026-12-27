package com.example.ebankservice.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Opération (débit ou crédit) enregistrée sur un compte. */
@Entity
@Table(name = "account_operations")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String accountId;
    private long customerId;
    private Instant operationDate;
    @Enumerated(EnumType.STRING)
    private OperationType type;
    private double amount;
    /** Solde du compte juste après l'opération (permet de calculer les soldes d'ouverture et de clôture). */
    private double balanceAfter;
    private String description;
}
