package com.example.ebankservice.controllers;

import com.example.ebankservice.entities.AccountOperation;
import com.example.ebankservice.entities.OperationType;
import com.example.ebankservice.services.OperationService;
import com.example.ebankservice.services.OperationSimulator;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
public class OperationRestController {

    public record OperationRequest(OperationType type, double amount, String description) {
    }

    private final OperationService operationService;
    private final OperationSimulator simulator;

    public OperationRestController(OperationService operationService, OperationSimulator simulator) {
        this.operationService = operationService;
        this.simulator = simulator;
    }

    @PostMapping("/accounts/{accountId}/operations")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountOperation addOperation(@PathVariable String accountId, @RequestBody OperationRequest request) {
        return operationService.addOperation(accountId, request.type(), request.amount(), request.description());
    }

    @GetMapping("/accounts/{accountId}/operations")
    public List<AccountOperation> accountOperations(@PathVariable String accountId) {
        return operationService.accountOperations(accountId);
    }

    /** Opérations de tous les comptes sur une période (utilisé par le service des relevés). */
    @GetMapping("/operations")
    public List<AccountOperation> operations(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return operationService.operationsBetween(from, to);
    }

    @GetMapping("/simulation")
    public Map<String, Boolean> simulationStatus() {
        return Map.of("running", simulator.isRunning());
    }

    @PostMapping("/simulation/{action}")
    public Map<String, Boolean> simulation(@PathVariable String action) {
        simulator.setRunning("start".equalsIgnoreCase(action));
        return Map.of("running", simulator.isRunning());
    }
}
