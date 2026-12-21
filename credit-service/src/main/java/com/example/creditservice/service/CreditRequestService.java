package com.example.creditservice.service;

import com.example.creditservice.entities.Channel;
import com.example.creditservice.entities.CreditRequest;
import com.example.creditservice.entities.CreditStatus;
import com.example.creditservice.repository.CreditRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Logique métier commune aux deux canaux (Angular et Telegram/MCP) :
 * mêmes règles de validation, même rattachement à l'identité vérifiée du client.
 */
@Service
@Transactional
public class CreditRequestService {
    public static final double MIN_AMOUNT = 1_000;
    public static final double MAX_AMOUNT = 2_000_000;
    public static final int MIN_DURATION = 6;
    public static final int MAX_DURATION = 360;

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CreditRequestRepository repository;

    public CreditRequestService(CreditRequestRepository repository) {
        this.repository = repository;
    }

    public CreditRequest create(Long customerId, String username, Double amount, Integer durationMonths, Channel channel) {
        if (customerId == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Votre compte n'est rattaché à aucun client E-Bank.");
        }
        validate(amount, durationMonths);
        CreditRequest request = new CreditRequest();
        request.setReference(newReference());
        request.setCustomerId(customerId);
        request.setCustomerUsername(username);
        request.setAmount(amount);
        request.setDurationMonths(durationMonths);
        request.setStatus(CreditStatus.EN_ATTENTE);
        request.setChannel(channel);
        request.setCreatedAt(Instant.now());
        return repository.save(request);
    }

    public void validate(Double amount, Integer durationMonths) {
        if (amount == null || amount.isNaN() || amount < MIN_AMOUNT || amount > MAX_AMOUNT) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Le montant doit être compris entre " + (long) MIN_AMOUNT + " et " + (long) MAX_AMOUNT + " DH.");
        }
        if (durationMonths == null || durationMonths < MIN_DURATION || durationMonths > MAX_DURATION) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La durée doit être comprise entre " + MIN_DURATION + " et " + MAX_DURATION + " mois.");
        }
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findByCustomer(Long customerId) {
        if (customerId == null) return List.of();
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    /** Liste pour le conseiller, avec filtres optionnels sur le statut et la période de dépôt. */
    @Transactional(readOnly = true)
    public List<CreditRequest> findAll(CreditStatus status, LocalDate from, LocalDate to) {
        ZoneId zone = ZoneId.systemDefault();
        Instant start = from == null ? null : from.atStartOfDay(zone).toInstant();
        Instant end = to == null ? null : to.plusDays(1).atStartOfDay(zone).toInstant();
        return repository.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> start == null || !r.getCreatedAt().isBefore(start))
                .filter(r -> end == null || r.getCreatedAt().isBefore(end))
                .toList();
    }

    @Transactional(readOnly = true)
    public CreditRequest getByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Demande introuvable : " + reference));
    }

    /** Accepte ou refuse une demande en attente. Une demande déjà traitée conserve sa décision. */
    public CreditRequest decide(String reference, CreditStatus decision, String reason, String advisor) {
        if (decision != CreditStatus.ACCEPTEE && decision != CreditStatus.REFUSEE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La décision doit être ACCEPTEE ou REFUSEE.");
        }
        if (reason == null || reason.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le motif de la décision est obligatoire.");
        }
        CreditRequest request = getByReference(reference);
        if (request.getStatus() != CreditStatus.EN_ATTENTE) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Cette demande a déjà été traitée (" + request.getStatus() + ") et conserve sa décision.");
        }
        request.setStatus(decision);
        request.setDecisionReason(reason.trim());
        request.setDecidedBy(advisor);
        request.setDecidedAt(Instant.now());
        return repository.save(request);
    }

    private String newReference() {
        String date = LocalDate.now().format(REF_DATE);
        String reference;
        do {
            StringBuilder sb = new StringBuilder("CR-").append(date).append('-');
            for (int i = 0; i < 6; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            reference = sb.toString();
        } while (repository.existsByReference(reference));
        return reference;
    }
}
