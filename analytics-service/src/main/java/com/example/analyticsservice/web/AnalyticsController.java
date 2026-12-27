package com.example.analyticsservice.web;

import com.example.analyticsservice.handlers.OperationEventHandler;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.kstream.Windowed;
import org.apache.kafka.streams.state.KeyValueIterator;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyWindowStore;
import org.springframework.cloud.stream.binder.kafka.streams.InteractiveQueryService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Expose les indicateurs calculés par Kafka Streams, en continu (Server-Sent Events, comme /analytics dans le TP). */
@RestController
public class AnalyticsController {

    /** Indicateurs d'un compte pour la période en cours. */
    public record AccountStats(String accountId, long operations, double totalDebit, double totalCredit) {
    }

    /** Ce qui est envoyé à Angular à chaque seconde. */
    public record AnalyticsSnapshot(long timestamp, long windowSeconds, long totalOperations,
                                    double totalDebit, double totalCredit, List<AccountStats> accounts) {
    }

    private final InteractiveQueryService interactiveQueryService;
    private final OperationEventHandler handler;

    public AnalyticsController(InteractiveQueryService interactiveQueryService, OperationEventHandler handler) {
        this.interactiveQueryService = interactiveQueryService;
        this.handler = handler;
    }

    @GetMapping(path = "/analytics", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<AnalyticsSnapshot> analytics() {
        return Flux.interval(Duration.ofSeconds(1)).map(sequence -> snapshot());
    }

    @GetMapping("/analytics/current")
    public AnalyticsSnapshot current() {
        return snapshot();
    }

    private AnalyticsSnapshot snapshot() {
        Instant now = Instant.now();
        Instant from = now.minus(handler.getWindow());
        Map<String, Long> counts = read(OperationEventHandler.COUNT_STORE, from, now);
        Map<String, Double> debits = read(OperationEventHandler.DEBIT_STORE, from, now);
        Map<String, Double> credits = read(OperationEventHandler.CREDIT_STORE, from, now);

        List<AccountStats> accounts = new ArrayList<>();
        for (Map.Entry<String, Long> e : counts.entrySet()) {
            accounts.add(new AccountStats(e.getKey(), e.getValue(),
                    round(debits.getOrDefault(e.getKey(), 0.0)), round(credits.getOrDefault(e.getKey(), 0.0))));
        }
        accounts.sort(Comparator.comparingLong(AccountStats::operations).reversed());
        return new AnalyticsSnapshot(now.toEpochMilli(), handler.getWindow().toSeconds(),
                accounts.stream().mapToLong(AccountStats::operations).sum(),
                round(accounts.stream().mapToDouble(AccountStats::totalDebit).sum()),
                round(accounts.stream().mapToDouble(AccountStats::totalCredit).sum()),
                accounts);
    }

    /** Lit la fenêtre en cours d'un store (on garde la valeur de la fenêtre la plus récente pour chaque compte). */
    private <V> Map<String, V> read(String storeName, Instant from, Instant to) {
        Map<String, V> result = new TreeMap<>();
        try {
            ReadOnlyWindowStore<String, V> store =
                    interactiveQueryService.getQueryableStore(storeName, QueryableStoreTypes.windowStore());
            try (KeyValueIterator<Windowed<String>, V> iterator = store.fetchAll(from, to)) {
                while (iterator.hasNext()) {
                    KeyValue<Windowed<String>, V> next = iterator.next();
                    result.put(next.key.key(), next.value);
                }
            }
        } catch (Exception e) {
            // store pas encore prêt (démarrage de Kafka Streams) : on renvoie une période vide
        }
        return result;
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
