package com.example.statementservice.web;

import com.example.statementservice.entities.Statement;
import com.example.statementservice.entities.StatementLine;
import com.example.statementservice.repository.StatementLineRepository;
import com.example.statementservice.repository.StatementRepository;
import com.example.statementservice.security.JwtClaims;
import com.example.statementservice.service.StatementJobService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/statements")
public class StatementController {

    /** Relevé avec ses lignes (consultation du détail). */
    public record StatementDetails(Statement statement, List<StatementLine> lines) {
    }

    private final StatementRepository statementRepository;
    private final StatementLineRepository lineRepository;
    private final StatementJobService jobService;

    public StatementController(StatementRepository statementRepository, StatementLineRepository lineRepository,
                               StatementJobService jobService) {
        this.statementRepository = statementRepository;
        this.lineRepository = lineRepository;
        this.jobService = jobService;
    }

    /** Lancement du job pour un mois (yyyy-MM). Peut être relancé : aucun doublon n'est créé. */
    @PostMapping("/generate")
    @PreAuthorize("hasRole('CONSEILLER')")
    public StatementJobService.JobResult generate(@RequestParam String month) throws Exception {
        YearMonth yearMonth;
        try {
            yearMonth = YearMonth.parse(month);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mois invalide, format attendu : yyyy-MM");
        }
        return jobService.run(yearMonth);
    }

    /** Espace client : uniquement ses propres relevés. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<Statement> myStatements(@AuthenticationPrincipal Jwt jwt) {
        Long customerId = JwtClaims.customerId(jwt);
        if (customerId == null) return List.of();
        return statementRepository.findByCustomerIdOrderByMonthDescAccountIdAsc(customerId);
    }

    /** Conseiller : tous les relevés, ou ceux d'un mois. */
    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<Statement> all(@RequestParam(required = false) String month) {
        return month == null || month.isBlank()
                ? statementRepository.findAllByOrderByMonthDescCustomerIdAscAccountIdAsc()
                : statementRepository.findByMonthOrderByCustomerIdAscAccountIdAsc(month);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT','CONSEILLER')")
    public StatementDetails details(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Statement statement = checkAccess(id, jwt);
        return new StatementDetails(statement, lineRepository.findByStatementIdOrderByOperationDateAscIdAsc(id));
    }

    /** Téléchargement du relevé au format CSV (ouvrable dans Excel). */
    @GetMapping("/{id}/download")
    @PreAuthorize("hasAnyRole('CLIENT','CONSEILLER')")
    public ResponseEntity<byte[]> download(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Statement s = checkAccess(id, jwt);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());
        StringBuilder csv = new StringBuilder();
        csv.append("Relevé de compte;").append(s.getAccountId()).append('\n');
        csv.append("Mois;").append(s.getMonth()).append('\n');
        csv.append("Solde d'ouverture;").append(fmt(s.getOpeningBalance())).append('\n');
        csv.append('\n').append("Date;Libellé;Débit;Crédit;Solde\n");
        for (StatementLine line : lineRepository.findByStatementIdOrderByOperationDateAscIdAsc(id)) {
            boolean debit = "DEBIT".equals(line.getType());
            csv.append(dateFormat.format(line.getOperationDate() == null ? Instant.EPOCH : line.getOperationDate())).append(';')
                    .append(line.getDescription() == null ? "" : line.getDescription().replace(';', ',')).append(';')
                    .append(debit ? fmt(line.getAmount()) : "").append(';')
                    .append(debit ? "" : fmt(line.getAmount())).append(';')
                    .append(fmt(line.getBalanceAfter())).append('\n');
        }
        csv.append('\n');
        csv.append("Total des débits;").append(fmt(s.getTotalDebit())).append('\n');
        csv.append("Total des crédits;").append(fmt(s.getTotalCredit())).append('\n');
        csv.append("Solde de clôture;").append(fmt(s.getClosingBalance())).append('\n');
        // BOM UTF-8 pour qu'Excel affiche correctement les accents
        byte[] body = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"releve-" + s.getMonth() + "-" + s.getAccountId().substring(0, 8) + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    /** Un client ne voit que ses relevés ; un conseiller voit tout. */
    private Statement checkAccess(Long id, Jwt jwt) {
        Statement statement = statementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Relevé introuvable"));
        if (!JwtClaims.hasRole(jwt, "CONSEILLER")) {
            Long customerId = JwtClaims.customerId(jwt);
            if (customerId == null || statement.getCustomerId() != customerId) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès interdit : ce relevé ne vous appartient pas.");
            }
        }
        return statement;
    }

    private static String fmt(double v) {
        return String.format(Locale.FRANCE, "%.2f", v);
    }
}
