package com.example.statementservice.repository;

import com.example.statementservice.entities.StatementLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatementLineRepository extends JpaRepository<StatementLine, Long> {
    List<StatementLine> findByStatementIdOrderByOperationDateAscIdAsc(Long statementId);
}
