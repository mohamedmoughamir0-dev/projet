package com.example.statementservice.batch;

import com.example.statementservice.feign.EbankRestClient;
import com.example.statementservice.model.AccountMonthOperations;
import com.example.statementservice.model.OperationDto;
import org.springframework.batch.infrastructure.item.ItemReader;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lecture : récupère auprès d'ebank-service les opérations du mois passé en paramètre,
 * puis renvoie un élément par compte ayant au moins une opération sur la période.
 */
public class StatementItemReader implements ItemReader<AccountMonthOperations> {
    private final EbankRestClient ebankRestClient;
    private final YearMonth month;
    private Iterator<AccountMonthOperations> iterator;

    public StatementItemReader(EbankRestClient ebankRestClient, YearMonth month) {
        this.ebankRestClient = ebankRestClient;
        this.month = month;
    }

    @Override
    public AccountMonthOperations read() {
        if (iterator == null) {
            List<OperationDto> operations = ebankRestClient.operations(
                    month.atDay(1).toString(), month.atEndOfMonth().toString());
            Map<String, List<OperationDto>> byAccount = operations.stream()
                    .sorted(Comparator.comparing(OperationDto::operationDate).thenComparing(OperationDto::id))
                    .collect(Collectors.groupingBy(OperationDto::accountId, LinkedHashMap::new, Collectors.toList()));
            iterator = byAccount.entrySet().stream()
                    .map(e -> new AccountMonthOperations(e.getKey(), e.getValue().get(0).customerId(),
                            month.toString(), e.getValue()))
                    .toList()
                    .iterator();
        }
        return iterator.hasNext() ? iterator.next() : null; // null = fin de la lecture
    }
}
