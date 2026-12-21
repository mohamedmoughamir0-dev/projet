package com.example.creditservice.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "credit_requests")
@Getter @Setter @NoArgsConstructor
public class CreditRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String reference;

    /** Identité vérifiée du client (claim customerId du token Keycloak ou liaison Telegram). */
    @Column(nullable = false)
    private Long customerId;

    private String customerUsername;

    @Column(nullable = false)
    private double amount;

    @Column(nullable = false)
    private int durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant decidedAt;
    private String decisionReason;
    private String decidedBy;
}
