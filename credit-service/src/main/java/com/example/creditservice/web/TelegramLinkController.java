package com.example.creditservice.web;

import com.example.creditservice.entities.LinkCode;
import com.example.creditservice.security.JwtClaims;
import com.example.creditservice.service.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/** Liaison du compte Telegram, uniquement depuis une session Angular authentifiée. */
@RestController
@RequestMapping("/telegram")
@PreAuthorize("hasRole('CLIENT')")
public class TelegramLinkController {

    public record LinkCodeResponse(String code, Instant expiresAt, String command) {
    }

    public record LinkStatus(boolean linked, String telegramUsername, Instant linkedAt) {
    }

    private final TelegramLinkService service;

    public TelegramLinkController(TelegramLinkService service) {
        this.service = service;
    }

    @PostMapping("/link-code")
    public LinkCodeResponse generateCode(@AuthenticationPrincipal Jwt jwt) {
        LinkCode code = service.generateCode(JwtClaims.customerId(jwt), JwtClaims.username(jwt));
        return new LinkCodeResponse(code.getCode(), code.getExpiresAt(), "/lier " + code.getCode());
    }

    @GetMapping("/link")
    public LinkStatus status(@AuthenticationPrincipal Jwt jwt) {
        return service.findByCustomerId(JwtClaims.customerId(jwt))
                .map(l -> new LinkStatus(true, l.getTelegramUsername(), l.getLinkedAt()))
                .orElse(new LinkStatus(false, null, null));
    }

    @DeleteMapping("/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal Jwt jwt) {
        service.unlink(JwtClaims.customerId(jwt));
    }
}
