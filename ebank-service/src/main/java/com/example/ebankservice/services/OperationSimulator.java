package com.example.ebankservice.services;

import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.entities.OperationType;
import com.example.ebankservice.repository.BankAccountRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/** Génère des opérations aléatoires (comme le Supplier du TP Kafka) pour la démonstration du tableau de bord. */
@Component
public class OperationSimulator {
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final Random random = new Random();
    private final BankAccountRepository accountRepository;
    private final OperationService operationService;

    public OperationSimulator(BankAccountRepository accountRepository, OperationService operationService) {
        this.accountRepository = accountRepository;
        this.operationService = operationService;
    }

    public boolean isRunning() {
        return running.get();
    }

    public void setRunning(boolean value) {
        running.set(value);
    }

    @Scheduled(fixedDelayString = "${ebank.simulation.delay-ms:2000}")
    public void tick() {
        if (!running.get()) return;
        List<BankAccount> accounts = accountRepository.findAll();
        if (accounts.isEmpty()) return;
        BankAccount account = accounts.get(random.nextInt(accounts.size()));
        boolean debit = random.nextBoolean() && account.getBalance() > 200;
        double amount = 20 + random.nextInt(debit ? (int) Math.min(800, account.getBalance() - 100) : 1500);
        try {
            operationService.addOperation(account.getId(), debit ? OperationType.DEBIT : OperationType.CREDIT, amount,
                    debit ? "Paiement carte (simulation)" : "Virement reçu (simulation)");
        } catch (Exception ignored) {
        }
    }
}
