package com.example.creditservice.repository;

import com.example.creditservice.entities.LinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LinkCodeRepository extends JpaRepository<LinkCode, String> {
    List<LinkCode> findByCustomerId(Long customerId);
}
