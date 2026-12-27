package com.example.ebankservice;

import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.entities.OperationType;
import com.example.ebankservice.repository.BankAccountRepository;
import com.example.ebankservice.services.EbankService;
import com.example.ebankservice.services.OperationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@SpringBootApplication
@EnableFeignClients
@EnableScheduling
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    /** Données fictives créées une seule fois (la base est maintenant un fichier, elle survit aux redémarrages). */
    @Bean
    CommandLineRunner commandLineRunner(EbankService ebankService, OperationService operationService,
                                        BankAccountRepository accountRepository) {
        return args -> {
            if (accountRepository.count() > 0) return;
            Random random = new Random(42);
            for (int i = 1; i <= 3; i++) {
                for (int j = 0; j < 5; j++) {
                    BankAccount account = ebankService.save(BankAccount.builder()
                            .type(random.nextBoolean() ? "current-account" : "saving-account")
                            .balance(Math.round(1000 + random.nextDouble() * 6000))
                            .customerId(i)
                            .build());
                    // ~12 opérations réparties sur les 3 derniers mois, dans l'ordre chronologique
                    List<Instant> dates = new ArrayList<>();
                    for (int k = 0; k < 12; k++) {
                        dates.add(Instant.now().minus(1 + random.nextInt(90), ChronoUnit.DAYS)
                                .minus(random.nextInt(24 * 60), ChronoUnit.MINUTES));
                    }
                    dates.sort(null);
                    for (Instant date : dates) {
                        boolean debit = random.nextBoolean() && accountRepository.findById(account.getId())
                                .map(a -> a.getBalance() > 500).orElse(false);
                        double amount = 50 + random.nextInt(debit ? 400 : 1200);
                        operationService.record(account.getId(), debit ? OperationType.DEBIT : OperationType.CREDIT, amount,
                                debit ? "Paiement carte" : "Virement reçu", date);
                    }
                }
            }
        };
    }
}
