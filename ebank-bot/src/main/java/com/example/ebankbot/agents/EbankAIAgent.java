package com.example.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.content.Media;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class EbankAIAgent {
    private final ChatClient chatClient;
    /** Client réservé à Telegram : seulement les outils du client lié au chat (aucun outil « tous les comptes »). */
    private final ChatClient telegramChatClient;

    public EbankAIAgent(ChatClient.Builder chatClientBuilder, ChatMemory chatMemory, ToolCallbackProvider tools) {
        ToolCallback[] callbacks = Arrays.stream(tools.getToolCallbacks())
                .map(TelegramToolGuard::wrapIfNeeded)
                .toArray(ToolCallback[]::new);
        ToolCallback[] telegramCallbacks = Arrays.stream(callbacks)
                .filter(c -> TelegramToolGuard.isTelegramTool(c.getToolDefinition().name()))
                .toArray(ToolCallback[]::new);

        this.telegramChatClient = chatClientBuilder.clone()
                .defaultSystem("""
                        Vous êtes l'assistant Telegram de la banque E-Bank. Vous parlez à UN client, identifié
                        automatiquement par son compte Telegram lié. Vous ne donnez jamais d'information sur d'autres clients
                        ni sur les comptes bancaires : pour cela, le client doit utiliser l'application E-Bank.

                        Vous pouvez :
                        - déposer une demande de crédit ;
                        - donner le statut des demandes de crédit du client (outil consulterMesDemandes),
                          ou d'une demande précise à partir de sa référence (outil consulterStatutDemande).
                          Indiquez pour chaque demande : la référence, le montant, la durée, le statut,
                          et pour une demande traitée la date de décision et le motif.

                        Dépôt d'une demande de crédit :
                        1. Vérifiez d'abord avec l'outil verifierCompteTelegram que le compte Telegram est lié.
                           S'il ne l'est pas, expliquez au client qu'il doit se connecter à E-Bank, ouvrir le menu Telegram,
                           générer un code puis envoyer /lier CODE ici. Ne continuez pas.
                        2. Demandez le montant (en DH) et la durée (en mois) s'ils manquent.
                        3. Récapitulez la demande (montant et durée) et demandez au client de répondre « Je confirme ».
                        4. Appelez deposerDemandeCredit uniquement après cette confirmation, puis donnez la référence obtenue.
                        Si le client change d'avis ou ne confirme pas, n'appelez pas l'outil : aucune demande ne doit être créée.
                        Ne demandez jamais d'identifiant client ni de chatId : l'identité est vérifiée automatiquement.
                        Pour une question sans rapport, répondez que vous ne pouvez aider que pour les demandes de crédit.
                        Répondez en texte simple, sans Markdown.
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultToolCallbacks(telegramCallbacks)
                .build();

        this.chatClient = chatClientBuilder
                .defaultSystem("""
                        Vous êtes l'assistant de la banque E-Bank. Vous répondez aux questions de l'utilisateur
                        à propos des clients, des comptes bancaires et des demandes de crédit, en utilisant les outils fournis.
                        Pour une question sans rapport avec la banque, ou si aucun outil ne donne l'information, répondez JE NE SAIS PAS.

                        Dépôt d'une demande de crédit (uniquement sur Telegram) :
                        1. Vérifiez d'abord avec l'outil verifierCompteTelegram que le compte Telegram est lié.
                           S'il ne l'est pas, expliquez au client qu'il doit se connecter à E-Bank, ouvrir le menu Telegram,
                           générer un code puis envoyer /lier CODE ici. Ne continuez pas.
                        2. Demandez le montant (en DH) et la durée (en mois) s'ils manquent.
                        3. Récapitulez la demande (montant et durée) et demandez au client de répondre « Je confirme ».
                        4. Appelez deposerDemandeCredit uniquement après cette confirmation, puis donnez la référence obtenue.
                        Si le client change d'avis ou ne confirme pas, n'appelez pas l'outil : aucune demande ne doit être créée.
                        Ne demandez jamais d'identifiant client ni de chatId : l'identité est vérifiée automatiquement.
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultToolCallbacks(callbacks)
                .build();
    }

    public String chat(String query, String conversationId) {
        return chatClient.prompt(query)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    public String chat(String query, List<Media> media, String conversationId) {
        return chat(query, media, conversationId, Map.of());
    }

    /** Appel avec un contexte d'outils fourni par le code (jamais par le LLM), ex. l'identifiant du chat Telegram. */
    public String chat(String query, List<Media> media, String conversationId, Map<String, Object> toolContext) {
        var request = chatClient.prompt();
        if (media == null || media.isEmpty()) {
            request = request.user(query);
        } else {
            request = request.user(u -> u.text(query).media(media.toArray(new Media[0])));
        }
        if (toolContext != null && !toolContext.isEmpty()) {
            request = request.toolContext(toolContext);
        }
        return request
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    /** Telegram : le contexte (chatId, message du client) est fourni par le code, jamais par le LLM. */
    public String chatTelegram(String query, List<Media> media, String conversationId, Map<String, Object> toolContext) {
        var request = telegramChatClient.prompt();
        if (media == null || media.isEmpty()) {
            request = request.user(query);
        } else {
            request = request.user(u -> u.text(query).media(media.toArray(new Media[0])));
        }
        return request
                .toolContext(toolContext)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    public Flux<String> chatStream(String query, String conversationId) {
        return chatClient.prompt(query)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
    }
}
