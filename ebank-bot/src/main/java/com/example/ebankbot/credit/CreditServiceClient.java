package com.example.ebankbot.credit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Appels directs (hors LLM) de credit-service pour les commandes /lier CODE et /demandes. */
@Component
public class CreditServiceClient {
    private final RestClient restClient;

    public CreditServiceClient(@Value("${credit.service.url}") String baseUrl,
                               @Value("${internal.api-key}") String internalKey) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Key", internalKey)
                .build();
    }

    /** @return le message à afficher au client Telegram */
    public String linkTelegram(Long chatId, String code, String telegramUsername) {
        Map<String, Object> body = new HashMap<>();
        body.put("chatId", chatId);
        body.put("code", code);
        body.put("telegramUsername", telegramUsername);
        try {
            Map<?, ?> response = restClient.post()
                    .uri("/internal/telegram/link")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            Object user = response == null ? null : response.get("customerUsername");
            return "✅ Votre compte Telegram est maintenant lié à E-Bank" + (user != null ? " (" + user + ")" : "")
                    + ". Vous pouvez déposer une demande de crédit ici.";
        } catch (RestClientResponseException e) {
            String message = e.getResponseBodyAsString();
            return "❌ Liaison impossible : " + (message.contains("\"message\"")
                    ? message.replaceAll(".*\"message\"\\s*:\\s*\"([^\"]*)\".*", "$1")
                    : "code invalide ou expiré.");
        } catch (Exception e) {
            return "❌ Service crédit indisponible, réessayez plus tard.";
        }
    }

    /** Commande /demandes : statut des demandes du client lié à ce chat. */
    public String myRequests(Long chatId) {
        try {
            Map<?, ?> response = restClient.get()
                    .uri(u -> u.path("/internal/telegram/requests").queryParam("chatId", chatId).build())
                    .retrieve()
                    .body(Map.class);
            if (response == null) return "❌ Service crédit indisponible, réessayez plus tard.";
            if (!Boolean.TRUE.equals(response.get("linked"))) return "🔗 " + response.get("message");
            List<?> requests = (List<?>) response.get("requests");
            if (requests == null || requests.isEmpty()) return "📭 Aucune demande de crédit pour le moment.";
            StringBuilder sb = new StringBuilder("📋 Vos demandes de crédit :\n");
            for (Object o : requests) {
                Map<?, ?> r = (Map<?, ?>) o;
                String status = String.valueOf(r.get("status"));
                String icon = switch (status) {
                    case "ACCEPTEE" -> "✅";
                    case "REFUSEE" -> "❌";
                    default -> "⏳";
                };
                sb.append("\n").append(icon).append(' ').append(r.get("reference"))
                        .append("\n   ").append(String.format("%,.0f", ((Number) r.get("amount")).doubleValue()))
                        .append(" DH sur ").append(r.get("durationMonths")).append(" mois — ").append(r.get("statut"))
                        .append("\n   Déposée le ").append(r.get("deposeeLe")).append(" (").append(r.get("channel")).append(')');
                if (r.get("decideeLe") != null) {
                    sb.append("\n   Décision le ").append(r.get("decideeLe"));
                    if (r.get("motif") != null) sb.append(" : ").append(r.get("motif"));
                }
                sb.append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return "❌ Service crédit indisponible, réessayez plus tard.";
        }
    }
}
