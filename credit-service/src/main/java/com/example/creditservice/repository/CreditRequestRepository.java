package com.example.creditservice.repository;

import com.example.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    List<CreditRequest> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<CreditRequest> findAllByOrderByCreatedAtDesc();

    Optional<CreditRequest> findByReference(String reference);

    boolean existsByReference(String reference);
}
