package com.example.creditservice.service;

import com.example.creditservice.entities.LinkCode;
import com.example.creditservice.entities.TelegramLink;
import com.example.creditservice.repository.LinkCodeRepository;
import com.example.creditservice.repository.TelegramLinkRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Liaison Telegram en deux temps :
 * 1. le client authentifié dans Angular génère un code à usage unique (valable 10 minutes) ;
 * 2. il envoie "/lier CODE" au bot, qui appelle ce service avec l'identifiant du chat.
 */
@Service
@Transactional
public class TelegramLinkService {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration CODE_VALIDITY = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final LinkCodeRepository codeRepository;
    private final TelegramLinkRepository linkRepository;

    public TelegramLinkService(LinkCodeRepository codeRepository, TelegramLinkRepository linkRepository) {
        this.codeRepository = codeRepository;
        this.linkRepository = linkRepository;
    }

    public LinkCode generateCode(Long customerId, String username) {
        if (customerId == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Votre compte n'est rattaché à aucun client E-Bank.");
        }
        codeRepository.deleteAll(codeRepository.findByCustomerId(customerId));
        LinkCode code = new LinkCode();
        String value;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            value = sb.toString();
        } while (codeRepository.existsById(value));
        code.setCode(value);
        code.setCustomerId(customerId);
        code.setCustomerUsername(username);
        code.setExpiresAt(Instant.now().plus(CODE_VALIDITY));
        return codeRepository.save(code);
    }

    public TelegramLink link(Long chatId, String rawCode, String telegramUsername) {
        if (chatId == null || rawCode == null || rawCode.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Code de liaison manquant.");
        }
        String value = rawCode.trim().toUpperCase();
        LinkCode code = codeRepository.findById(value)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Code de liaison invalide."));
        codeRepository.delete(code); // usage unique
        if (code.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Code de liaison expiré. Générez-en un nouveau dans E-Bank.");
        }
        // un seul chat Telegram par client et un seul client par chat
        linkRepository.findByCustomerId(code.getCustomerId()).ifPresent(linkRepository::delete);
        linkRepository.findById(chatId).ifPresent(linkRepository::delete);
        linkRepository.flush();

        TelegramLink link = new TelegramLink();
        link.setChatId(chatId);
        link.setCustomerId(code.getCustomerId());
        link.setCustomerUsername(code.getCustomerUsername());
        link.setTelegramUsername(telegramUsername);
        link.setLinkedAt(Instant.now());
        return linkRepository.save(link);
    }

    @Transactional(readOnly = true)
    public Optional<TelegramLink> findByChatId(Long chatId) {
        return chatId == null ? Optional.empty() : linkRepository.findById(chatId);
    }

    @Transactional(readOnly = true)
    public Optional<TelegramLink> findByCustomerId(Long customerId) {
        return customerId == null ? Optional.empty() : linkRepository.findByCustomerId(customerId);
    }

    public void unlink(Long customerId) {
        linkRepository.findByCustomerId(customerId).ifPresent(linkRepository::delete);
    }
}
