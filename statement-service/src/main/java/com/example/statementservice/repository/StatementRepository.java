package com.example.statementservice.repository;

import com.example.statementservice.entities.Statement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StatementRepository extends JpaRepository<Statement, Long> {
    Optional<Statement> findByAccountIdAndMonth(String accountId, String month);

    List<Statement> findByCustomerIdOrderByMonthDescAccountIdAsc(long customerId);

    List<Statement> findByMonthOrderByCustomerIdAscAccountIdAsc(String month);

    List<Statement> findAllByOrderByMonthDescCustomerIdAscAccountIdAsc();

    long countByMonth(String month);
}
