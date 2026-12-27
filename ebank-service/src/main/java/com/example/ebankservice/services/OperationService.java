package com.example.ebankservice.services;

import com.example.ebankservice.entities.AccountOperation;
import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.entities.OperationType;
import com.example.ebankservice.events.OperationEvent;
import com.example.ebankservice.repository.AccountOperationRepository;
import com.example.ebankservice.repository.BankAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional
public class OperationService {
    public static final String OPERATIONS_TOPIC = "bank-operations";
    private static final Logger log = LoggerFactory.getLogger(OperationService.class);

    private final BankAccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;
    private final StreamBridge streamBridge;

    public OperationService(BankAccountRepository accountRepository, AccountOperationRepository operationRepository,
                            StreamBridge streamBridge) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
        this.streamBridge = streamBridge;
    }

    /** Enregistre une opération, met à jour le solde puis publie l'événement dans Kafka. */
    public AccountOperation addOperation(String accountId, OperationType type, double amount, String description) {
        AccountOperation operation = record(accountId, type, amount, description, Instant.now());
        publish(operation);
        return operation;
    }

    /** Enregistrement seul, sans publication (utilisé pour les données fictives à des dates passées). */
    public AccountOperation record(String accountId, OperationType type, double amount, String description, Instant date) {
        if (type == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le type (DEBIT ou CREDIT) est obligatoire");
        if (!(amount > 0)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant doit être positif");
        BankAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable : " + accountId));
        if (type == OperationType.DEBIT && account.getBalance() < amount) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solde insuffisant");
        }
        double balance = type == OperationType.DEBIT ? account.getBalance() - amount : account.getBalance() + amount;
        account.setBalance(round(balance));
        accountRepository.save(account);
        return operationRepository.save(AccountOperation.builder()
                .accountId(accountId)
                .customerId(account.getCustomerId())
                .operationDate(date)
                .type(type)
                .amount(round(amount))
                .balanceAfter(account.getBalance())
                .description(description)
                .build());
    }

    @Transactional(readOnly = true)
    public List<AccountOperation> accountOperations(String accountId) {
        return operationRepository.findByAccountIdOrderByOperationDateDesc(accountId);
    }

    /** Opérations de tous les comptes sur une période [from, to] (dates incluses), triées par date. */
    @Transactional(readOnly = true)
    public List<AccountOperation> operationsBetween(LocalDate from, LocalDate to) {
        ZoneId zone = ZoneId.systemDefault();
        return operationRepository.findByOperationDateGreaterThanEqualAndOperationDateLessThanOrderByOperationDateAscIdAsc(
                from.atStartOfDay(zone).toInstant(), to.plusDays(1).atStartOfDay(zone).toInstant());
    }

    private void publish(AccountOperation op) {
        OperationEvent event = new OperationEvent(op.getId(), op.getAccountId(), op.getCustomerId(), op.getType().name(),
                op.getAmount(), op.getBalanceAfter(), op.getOperationDate().toEpochMilli());
        try {
            streamBridge.send(OPERATIONS_TOPIC, event);
        } catch (Exception e) {
            // l'opération reste enregistrée même si Kafka est arrêté
            log.warn("Publication Kafka impossible pour l'opération {} : {}", op.getId(), e.getMessage());
        }
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
