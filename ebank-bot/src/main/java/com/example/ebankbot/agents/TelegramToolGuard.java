package com.example.ebankbot.agents;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;

/**
 * Enveloppe les outils MCP de credit-service qui dépendent de l'identité Telegram.
 * <ul>
 *   <li>le paramètre chatId est retiré du schéma vu par le LLM et rempli ici, en Java,
 *       avec l'identifiant réel du chat : le LLM ne peut pas agir au nom d'un autre client ;</li>
 *   <li>le dépôt n'est transmis que si le dernier message du client est une confirmation explicite.
 *       Un échange interrompu avant confirmation ne crée donc aucune demande ;</li>
 *   <li>extension : les outils de suivi (consulterMesDemandes, consulterStatutDemande) ne renvoient
 *       que les demandes du client lié à ce chat.</li>
 * </ul>
 */
public class TelegramToolGuard implements ToolCallback {
    public static final String CHAT_ID = "telegramChatId";
    public static final String USER_MESSAGE = "userMessage";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ToolCallback delegate;
    private final boolean requiresConfirmation;
    private final ToolDefinition definition;

    private TelegramToolGuard(ToolCallback delegate, boolean requiresConfirmation) {
        this.delegate = delegate;
        this.requiresConfirmation = requiresConfirmation;
        this.definition = withoutChatId(delegate.getToolDefinition());
    }

    /** Outils de credit-service qui agissent pour le client lié au chat Telegram (chatId injecté ici). */
    private static final String[] TELEGRAM_TOOLS = {
            "verifierCompteTelegram", "deposerDemandeCredit", "consulterMesDemandes", "consulterStatutDemande"};

    public static ToolCallback wrapIfNeeded(ToolCallback callback) {
        String name = callback.getToolDefinition().name();
        if (name.contains("deposerDemandeCredit")) return new TelegramToolGuard(callback, true);
        if (isTelegramTool(name)) return new TelegramToolGuard(callback, false);
        return callback;
    }

    /** Seuls ces outils sont proposés au LLM sur Telegram (pas « tous les comptes », « tous les clients »...). */
    public static boolean isTelegramTool(String toolName) {
        for (String t : TELEGRAM_TOOLS) {
            if (toolName.contains(t)) return true;
        }
        return false;
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return definition;
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        return call(toolInput, null);
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        Map<String, Object> context = toolContext == null ? Map.of() : toolContext.getContext();
        Object chatId = context.get(CHAT_ID);
        if (!(chatId instanceof Number)) {
            return "ERREUR : cette opération n'est disponible que depuis Telegram, avec un compte lié. Aucune demande n'a été créée.";
        }
        if (requiresConfirmation && !isExplicitConfirmation((String) context.get(USER_MESSAGE))) {
            return "ERREUR : pas de confirmation explicite. Aucune demande n'a été créée. "
                    + "Récapitule le montant et la durée, puis demande au client de répondre « Je confirme ».";
        }
        try {
            ObjectNode args = (toolInput == null || toolInput.isBlank())
                    ? MAPPER.createObjectNode()
                    : (ObjectNode) MAPPER.readTree(toolInput);
            args.put("chatId", ((Number) chatId).longValue());
            return delegate.call(MAPPER.writeValueAsString(args));
        } catch (Exception e) {
            return "ERREUR : " + e.getMessage();
        }
    }

    /** "Je confirme", "oui je confirme", "confirmé"... mais pas "je ne confirme pas" ni "annule". */
    static boolean isExplicitConfirmation(String message) {
        if (message == null) return false;
        String m = Normalizer.normalize(message, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
        if (m.matches(".*\\b(pas|non|annule|annuler|stop)\\b.*")) return false;
        return m.matches(".*\\bconfirm(e|es|er|ation)?\\b.*");
    }

    private static ToolDefinition withoutChatId(ToolDefinition original) {
        try {
            ObjectNode schema = (ObjectNode) MAPPER.readTree(original.inputSchema());
            JsonNode properties = schema.get("properties");
            if (properties instanceof ObjectNode props) props.remove("chatId");
            JsonNode required = schema.get("required");
            if (required instanceof ArrayNode requiredArray) {
                ArrayNode filtered = MAPPER.createArrayNode();
                requiredArray.forEach(n -> {
                    if (!"chatId".equals(n.asText())) filtered.add(n);
                });
                schema.set("required", filtered);
            }
            return ToolDefinition.builder()
                    .name(original.name())
                    .description(original.description())
                    .inputSchema(MAPPER.writeValueAsString(schema))
                    .build();
        } catch (Exception e) {
            return original;
        }
    }
}
