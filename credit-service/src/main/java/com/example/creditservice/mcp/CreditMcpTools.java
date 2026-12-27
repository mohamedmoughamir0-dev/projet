package com.example.creditservice.mcp;

import com.example.creditservice.entities.Channel;
import com.example.creditservice.entities.CreditRequest;
import com.example.creditservice.entities.TelegramLink;
import com.example.creditservice.service.CreditRequestService;
import com.example.creditservice.service.CreditTrackingService;
import com.example.creditservice.service.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * Outils MCP utilisés par le chatbot Telegram.
 * Le paramètre chatId n'est jamais choisi par le LLM : le bot le remplace par
 * l'identifiant réel du chat Telegram avant l'appel (voir TelegramToolGuard dans ebank-bot).
 */
@Component
public class CreditMcpTools {

    public record TelegramAccount(boolean linked, String customerUsername, String message) {
    }

    public record CreditDeposit(String reference, String status, double amount, int durationMonths, String message) {
    }

    private final CreditRequestService creditService;
    private final TelegramLinkService linkService;
    private final CreditTrackingService trackingService;

    public CreditMcpTools(CreditRequestService creditService, TelegramLinkService linkService,
                          CreditTrackingService trackingService) {
        this.creditService = creditService;
        this.linkService = linkService;
        this.trackingService = trackingService;
    }

    @McpTool(description = "Vérifie si le chat Telegram courant est lié à un client E-Bank. "
            + "À appeler avant de commencer une demande de crédit.")
    public TelegramAccount verifierCompteTelegram(
            @McpToolParam(description = "Identifiant du chat Telegram (rempli automatiquement)") Long chatId) {
        return linkService.findByChatId(chatId)
                .map(l -> new TelegramAccount(true, l.getCustomerUsername(),
                        "Compte Telegram lié au client " + l.getCustomerUsername() + "."))
                .orElse(new TelegramAccount(false, null,
                        "Compte Telegram non lié. Le client doit générer un code dans E-Bank (menu Telegram) "
                                + "puis envoyer /lier CODE au bot."));
    }

    @McpTool(description = "Dépose une demande de crédit pour le client lié au chat Telegram courant. "
            + "À appeler UNIQUEMENT après avoir récapitulé le montant et la durée et reçu la confirmation explicite "
            + "du client (« Je confirme »). Retourne la référence de la demande.")
    public CreditDeposit deposerDemandeCredit(
            @McpToolParam(description = "Identifiant du chat Telegram (rempli automatiquement)") Long chatId,
            @McpToolParam(description = "Montant du crédit en dirhams (entre 1000 et 2000000)") Double montant,
            @McpToolParam(description = "Durée du crédit en mois (entre 6 et 360)") Integer dureeMois) {
        TelegramLink link = linkService.findByChatId(chatId)
                .orElseThrow(() -> new IllegalStateException(
                        "Compte Telegram non lié : aucune demande créée. Le client doit d'abord lier son compte depuis E-Bank."));
        CreditRequest request = creditService.create(link.getCustomerId(), link.getCustomerUsername(),
                montant, dureeMois, Channel.TELEGRAM);
        return new CreditDeposit(request.getReference(), request.getStatus().name(), request.getAmount(),
                request.getDurationMonths(), "Demande enregistrée avec la référence " + request.getReference() + ".");
    }

    // ----- Extension : suivi des demandes via Telegram -----

    @McpTool(description = "Liste les demandes de crédit du client lié au chat Telegram courant, avec leur statut "
            + "(En attente, Acceptée, Refusée), la date de dépôt, la date de décision et le motif. "
            + "À appeler quand le client demande où en sont ses demandes.")
    public CreditTrackingService.MyRequests consulterMesDemandes(
            @McpToolParam(description = "Identifiant du chat Telegram (rempli automatiquement)") Long chatId) {
        return trackingService.myRequests(chatId);
    }

    @McpTool(description = "Donne le statut d'une demande de crédit précise du client lié au chat Telegram courant, "
            + "à partir de sa référence (ex. CR-20261227-ABC123).")
    public CreditTrackingService.MyRequests consulterStatutDemande(
            @McpToolParam(description = "Identifiant du chat Telegram (rempli automatiquement)") Long chatId,
            @McpToolParam(description = "Référence de la demande, ex. CR-20261227-ABC123") String reference) {
        return trackingService.oneRequest(chatId, reference);
    }
}
