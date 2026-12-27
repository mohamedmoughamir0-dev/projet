package com.example.ebankservice.repository;

import com.example.ebankservice.entities.AccountOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface AccountOperationRepository extends JpaRepository<AccountOperation, Long> {
    List<AccountOperation> findByAccountIdOrderByOperationDateDesc(String accountId);

    List<AccountOperation> findByOperationDateGreaterThanEqualAndOperationDateLessThanOrderByOperationDateAscIdAsc(
            Instant from, Instant to);
}
