package com.example.statementservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Une opération du mois, recopiée dans le relevé. */
@Entity
@Table(name = "statement_lines")
@Getter @Setter @NoArgsConstructor
public class StatementLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "statement_id")
    @JsonIgnore
    private Statement statement;
    private Long operationId;
    private Instant operationDate;
    private String description;
    private String type;
    private double amount;
    private double balanceAfter;
}
