package com.example.statementservice.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Relevé mensuel d'un compte. Unicité garantie par compte et par mois (contrainte en base). */
@Entity
@Table(name = "statements", uniqueConstraints = @UniqueConstraint(name = "uk_statement_account_month",
        columnNames = {"account_id", "statement_month"}))
@Getter @Setter @NoArgsConstructor
public class Statement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "account_id", nullable = false)
    private String accountId;
    private long customerId;
    /** Mois du relevé au format yyyy-MM. */
    @Column(name = "statement_month", nullable = false, length = 7)
    private String month;
    private double openingBalance;
    private double closingBalance;
    private double totalDebit;
    private double totalCredit;
    private int operationsCount;
    private Instant generatedAt;

    @OneToMany(mappedBy = "statement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("operationDate ASC, id ASC")
    @JsonIgnore
    private List<StatementLine> lines = new ArrayList<>();

    public void replaceLines(List<StatementLine> newLines) {
        lines.clear();
        for (StatementLine line : newLines) {
            line.setStatement(this);
            lines.add(line);
        }
    }
}
