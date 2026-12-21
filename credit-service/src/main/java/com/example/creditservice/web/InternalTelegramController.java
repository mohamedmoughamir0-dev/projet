package com.example.creditservice.web;

import com.example.creditservice.entities.TelegramLink;
import com.example.creditservice.service.ApiException;
import com.example.creditservice.service.TelegramLinkService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoint appelé uniquement par le bot (commande "/lier CODE").
 * Non accessible via la gateway et protégé par une clé interne partagée.
 */
@RestController
@RequestMapping("/internal/telegram")
public class InternalTelegramController {

    public record LinkRequest(Long chatId, String code, String telegramUsername) {
    }

    public record LinkResponse(String customerUsername) {
    }

    private final TelegramLinkService service;
    private final String internalKey;

    public InternalTelegramController(TelegramLinkService service, @Value("${internal.api-key}") String internalKey) {
        this.service = service;
        this.internalKey = internalKey;
    }

    @PostMapping("/link")
    public LinkResponse link(@RequestHeader(name = "X-Internal-Key", required = false) String key,
                             @RequestBody LinkRequest body) {
        if (key == null || !key.equals(internalKey)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Clé interne invalide.");
        }
        TelegramLink link = service.link(body.chatId(), body.code(), body.telegramUsername());
        return new LinkResponse(link.getCustomerUsername());
    }
}
