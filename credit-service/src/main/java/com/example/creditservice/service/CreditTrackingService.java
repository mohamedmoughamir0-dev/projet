package com.example.creditservice.service;

import com.example.creditservice.entities.CreditRequest;
import com.example.creditservice.entities.CreditStatus;
import com.example.creditservice.entities.TelegramLink;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Extension « suivi via Telegram » : le client lié à un chat Telegram consulte le statut
 * de SES demandes de crédit (jamais celles d'un autre client).
 */
@Service
@Transactional(readOnly = true)
public class CreditTrackingService {

    public record RequestStatus(String reference, double amount, int durationMonths, String channel,
                                String status, String statut, String deposeeLe, String decideeLe, String motif) {
    }

    public record MyRequests(boolean linked, String customerUsername, int count, List<RequestStatus> requests, String message) {
    }

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final TelegramLinkService linkService;
    private final CreditRequestService creditService;

    public CreditTrackingService(TelegramLinkService linkService, CreditRequestService creditService) {
        this.linkService = linkService;
        this.creditService = creditService;
    }

    /** Toutes les demandes du client lié au chat, de la plus récente à la plus ancienne. */
    public MyRequests myRequests(Long chatId) {
        Optional<TelegramLink> link = chatId == null ? Optional.empty() : linkService.findByChatId(chatId);
        if (link.isEmpty()) {
            return new MyRequests(false, null, 0, List.of(), notLinkedMessage());
        }
        List<RequestStatus> requests = creditService.findByCustomer(link.get().getCustomerId()).stream()
                .map(CreditTrackingService::toStatus)
                .toList();
        String message = requests.isEmpty()
                ? "Aucune demande de crédit pour le moment."
                : requests.size() + " demande(s) de crédit trouvée(s).";
        return new MyRequests(true, link.get().getCustomerUsername(), requests.size(), requests, message);
    }

    /** Une demande par sa référence, seulement si elle appartient au client lié au chat. */
    public MyRequests oneRequest(Long chatId, String reference) {
        MyRequests all = myRequests(chatId);
        if (!all.linked()) return all;
        String ref = reference == null ? "" : reference.trim();
        List<RequestStatus> found = all.requests().stream()
                .filter(r -> r.reference().equalsIgnoreCase(ref))
                .toList();
        String message = found.isEmpty()
                ? "Aucune demande avec la référence " + ref + " pour ce client."
                : "Demande " + found.get(0).reference() + " : " + found.get(0).statut() + ".";
        return new MyRequests(true, all.customerUsername(), found.size(), found, message);
    }

    static RequestStatus toStatus(CreditRequest r) {
        return new RequestStatus(
                r.getReference(), r.getAmount(), r.getDurationMonths(), r.getChannel().name(),
                r.getStatus().name(), label(r.getStatus()),
                FORMAT.format(r.getCreatedAt()),
                r.getDecidedAt() == null ? null : FORMAT.format(r.getDecidedAt()),
                r.getDecisionReason());
    }

    static String label(CreditStatus status) {
        return switch (status) {
            case EN_ATTENTE -> "En attente";
            case ACCEPTEE -> "Acceptée";
            case REFUSEE -> "Refusée";
        };
    }

    static String notLinkedMessage() {
        return "Compte Telegram non lié. Le client doit générer un code dans E-Bank (menu Telegram) "
                + "puis envoyer /lier CODE au bot.";
    }
}
