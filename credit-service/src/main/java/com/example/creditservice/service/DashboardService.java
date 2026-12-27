package com.example.creditservice.service;

import com.example.creditservice.entities.Channel;
import com.example.creditservice.entities.CreditRequest;
import com.example.creditservice.entities.CreditStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Indicateurs du tableau de bord conseiller : les deux canaux (Angular et Telegram) alimentent les mêmes chiffres. */
@Service
public class DashboardService {

    public record DashboardStats(long total, long pending, long accepted, long refused,
                                 Double averageDecisionSeconds, Map<Channel, Long> byChannel,
                                 LocalDate from, LocalDate to) {
    }

    private final CreditRequestService creditRequestService;

    public DashboardService(CreditRequestService creditRequestService) {
        this.creditRequestService = creditRequestService;
    }

    /** Statistiques des demandes déposées dans la période [from, to] (bornes optionnelles). */
    public DashboardStats stats(LocalDate from, LocalDate to) {
        List<CreditRequest> requests = creditRequestService.findAll(null, from, to);
        long pending = requests.stream().filter(r -> r.getStatus() == CreditStatus.EN_ATTENTE).count();
        long accepted = requests.stream().filter(r -> r.getStatus() == CreditStatus.ACCEPTEE).count();
        long refused = requests.stream().filter(r -> r.getStatus() == CreditStatus.REFUSEE).count();
        // délai moyen entre le dépôt et la décision, pour les demandes traitées
        Double average = requests.stream()
                .filter(r -> r.getDecidedAt() != null)
                .mapToLong(r -> Duration.between(r.getCreatedAt(), r.getDecidedAt()).getSeconds())
                .average()
                .stream().boxed().findFirst().orElse(null);
        Map<Channel, Long> byChannel = new EnumMap<>(Channel.class);
        for (Channel channel : Channel.values()) {
            byChannel.put(channel, requests.stream().filter(r -> r.getChannel() == channel).count());
        }
        return new DashboardStats(requests.size(), pending, accepted, refused, average, byChannel, from, to);
    }
}
