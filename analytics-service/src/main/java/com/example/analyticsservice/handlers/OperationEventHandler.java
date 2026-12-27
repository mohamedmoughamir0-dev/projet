package com.example.analyticsservice.handlers;

import com.example.analyticsservice.events.OperationEvent;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.TimeWindows;
import org.apache.kafka.streams.state.WindowStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Function;

/**
 * Traitement Kafka Streams (même démarche que kStream() dans le TP Kafka du cours) :
 * pour chaque compte et chaque période (fenêtre de temps), on calcule le nombre d'opérations
 * et les montants cumulés des débits et des crédits. Les résultats sont matérialisés dans
 * des stores interrogés par AnalyticsController.
 */
@Component
public class OperationEventHandler {
    public static final String COUNT_STORE = "operations-count-store";
    public static final String DEBIT_STORE = "debit-total-store";
    public static final String CREDIT_STORE = "credit-total-store";

    private final Duration window;

    public OperationEventHandler(@Value("${analytics.window-seconds:60}") long windowSeconds) {
        this.window = Duration.ofSeconds(windowSeconds);
    }

    public Duration getWindow() {
        return window;
    }

    @Bean
    public Function<KStream<String, OperationEvent>, KStream<String, Long>> operationsAnalytics() {
        return stream -> {
            // clé = identifiant du compte, valeur = montant signé (débit négatif, crédit positif)
            KStream<String, Double> amounts = stream
                    .filter((k, v) -> v != null && v.accountId() != null)
                    .map((k, v) -> new KeyValue<>(v.accountId(), "DEBIT".equals(v.type()) ? -v.amount() : v.amount()));
            Grouped<String, Double> grouped = Grouped.with(Serdes.String(), Serdes.Double());
            TimeWindows windows = TimeWindows.ofSizeWithNoGrace(window);

            amounts.filter((k, v) -> v < 0)
                    .mapValues(v -> -v)
                    .groupByKey(grouped)
                    .windowedBy(windows)
                    .reduce(Double::sum, doubleStore(DEBIT_STORE));

            amounts.filter((k, v) -> v > 0)
                    .groupByKey(grouped)
                    .windowedBy(windows)
                    .reduce(Double::sum, doubleStore(CREDIT_STORE));

            return amounts
                    .groupByKey(grouped)
                    .windowedBy(windows)
                    .count(Materialized.as(COUNT_STORE))
                    .toStream()
                    .map((k, v) -> new KeyValue<>(k.key(), v));
        };
    }

    private static Materialized<String, Double, WindowStore<Bytes, byte[]>> doubleStore(String name) {
        return Materialized.<String, Double, WindowStore<Bytes, byte[]>>as(name)
                .withKeySerde(Serdes.String())
                .withValueSerde(Serdes.Double());
    }
}
