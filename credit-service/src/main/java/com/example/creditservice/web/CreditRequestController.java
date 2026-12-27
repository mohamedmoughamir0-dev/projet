package com.example.creditservice.web;

import com.example.creditservice.entities.Channel;
import com.example.creditservice.entities.CreditRequest;
import com.example.creditservice.entities.CreditStatus;
import com.example.creditservice.security.JwtClaims;
import com.example.creditservice.service.ApiException;
import com.example.creditservice.service.CreditRequestService;
import com.example.creditservice.service.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credit-requests")
public class CreditRequestController {

    public record NewCreditRequest(Double amount, Integer durationMonths) {
    }

    public record DecisionRequest(CreditStatus decision, String reason) {
    }

    private final CreditRequestService service;
    private final DashboardService dashboardService;

    public CreditRequestController(CreditRequestService service, DashboardService dashboardService) {
        this.service = service;
        this.dashboardService = dashboardService;
    }

    /** Tableau de bord conseiller : compteurs par statut, délai moyen de décision, filtre sur la période de dépôt. */
    @GetMapping("/stats")
    @PreAuthorize("hasRole('CONSEILLER')")
    public DashboardService.DashboardStats stats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return dashboardService.stats(from, to);
    }

    /** Dépôt depuis Angular : l'identité vient du token, jamais du corps de la requête. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditRequest create(@RequestBody NewCreditRequest body, @AuthenticationPrincipal Jwt jwt) {
        return service.create(JwtClaims.customerId(jwt), JwtClaims.username(jwt),
                body.amount(), body.durationMonths(), Channel.ANGULAR);
    }

    /** Espace client : uniquement ses propres demandes (Angular et Telegram). */
    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequest> myRequests(@AuthenticationPrincipal Jwt jwt) {
        return service.findByCustomer(JwtClaims.customerId(jwt));
    }

    /** Liste conseiller, filtrable par statut et période de dépôt (yyyy-MM-dd). */
    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<CreditRequest> all(@RequestParam(required = false) CreditStatus status,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findAll(status, from, to);
    }

    /** Un client ne peut consulter que ses propres demandes ; un conseiller peut tout consulter. */
    @GetMapping("/{reference}")
    @PreAuthorize("hasAnyRole('CLIENT','CONSEILLER')")
    public CreditRequest one(@PathVariable String reference, @AuthenticationPrincipal Jwt jwt) {
        CreditRequest request = service.getByReference(reference);
        if (!JwtClaims.hasRole(jwt, "CONSEILLER")
                && !request.getCustomerId().equals(JwtClaims.customerId(jwt))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Accès interdit : cette demande ne vous appartient pas.");
        }
        return request;
    }

    @PutMapping("/{reference}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditRequest decide(@PathVariable String reference, @RequestBody DecisionRequest body,
                                @AuthenticationPrincipal Jwt jwt) {
        return service.decide(reference, body.decision(), body.reason(), JwtClaims.username(jwt));
    }
}
