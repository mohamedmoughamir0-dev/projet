package com.example.ebankbot.credit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.HashMap;
import java.util.Map;

/** Appel direct (hors LLM) de credit-service pour la commande /lier CODE. */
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
}
