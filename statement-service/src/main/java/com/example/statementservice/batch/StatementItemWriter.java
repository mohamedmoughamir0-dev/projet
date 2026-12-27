package com.example.statementservice.batch;

import com.example.statementservice.entities.Statement;
import com.example.statementservice.repository.StatementRepository;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

/**
 * Écriture : enregistre les relevés en garantissant un seul relevé par compte et par mois.
 * Si le job est relancé pour le même mois, le relevé existant est mis à jour au lieu d'être dupliqué
 * (et la contrainte unique en base empêche tout doublon).
 */
public class StatementItemWriter implements ItemWriter<Statement> {
    private final StatementRepository repository;

    public StatementItemWriter(StatementRepository repository) {
        this.repository = repository;
    }

    @Override
    public void write(Chunk<? extends Statement> chunk) {
        for (Statement computed : chunk) {
            Statement target = repository.findByAccountIdAndMonth(computed.getAccountId(), computed.getMonth())
                    .orElseGet(Statement::new);
            target.setAccountId(computed.getAccountId());
            target.setCustomerId(computed.getCustomerId());
            target.setMonth(computed.getMonth());
            target.setOpeningBalance(computed.getOpeningBalance());
            target.setClosingBalance(computed.getClosingBalance());
            target.setTotalDebit(computed.getTotalDebit());
            target.setTotalCredit(computed.getTotalCredit());
            target.setOperationsCount(computed.getOperationsCount());
            target.setGeneratedAt(computed.getGeneratedAt());
            target.replaceLines(computed.getLines().stream().toList());
            repository.save(target);
        }
    }
}
