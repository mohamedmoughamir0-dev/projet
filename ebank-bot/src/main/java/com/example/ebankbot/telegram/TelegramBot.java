package com.example.ebankbot.telegram;

import com.example.ebankbot.agents.EbankAIAgent;
import com.example.ebankbot.agents.TelegramToolGuard;
import com.example.ebankbot.credit.CreditServiceClient;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
public class TelegramBot implements LongPollingSingleThreadUpdateConsumer {
    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final int TELEGRAM_MAX_LENGTH = 4096;

    private final EbankAIAgent aiAgent;
    private final CreditServiceClient creditServiceClient;
    private final String telegramBotToken;
    private TelegramClient telegramClient;
    private TelegramBotsLongPollingApplication botsApplication;
    private final ExecutorService llmExecutor = Executors.newFixedThreadPool(2);
    private final Map<Long, CompletableFuture<Void>> chatQueues = new ConcurrentHashMap<>();

    public TelegramBot(EbankAIAgent aiAgent, CreditServiceClient creditServiceClient,
                       @Value("${telegram.token:}") String telegramBotToken) {
        this.aiAgent = aiAgent;
        this.creditServiceClient = creditServiceClient;
        this.telegramBotToken = telegramBotToken == null ? "" : telegramBotToken.trim();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void registerTelegramBot() {
        if (telegramBotToken.isBlank()) {
            log.warn("telegram.token is not set, Telegram bot disabled");
            return;
        }
        try {
            telegramClient = new OkHttpTelegramClient(telegramBotToken);
            botsApplication = new TelegramBotsLongPollingApplication();
            botsApplication.registerBot(telegramBotToken, this);
            log.info("Telegram bot started");
        } catch (Exception e) {
            log.error("Telegram bot disabled: could not start ({}). Check telegram.token (from @BotFather).", e.getMessage());
        }
    }

    @Override
    public void consume(Update telegramRequest) {
        if (!telegramRequest.hasMessage()) return;
        Message message = telegramRequest.getMessage();
        Long chatId = message.getChatId();
        String text = message.hasText() ? message.getText() : message.getCaption();
        try {
            // Commandes traitées tout de suite en Java, sans passer par le LLM ni attendre la file
            if (handleCommand(chatId, message, text)) return;
        } catch (Exception e) {
            log.error("Error while handling Telegram command", e);
            return;
        }
        // Les questions au LLM sont traitées en arrière-plan (une à la fois par chat, dans l'ordre),
        // pour qu'une réponse lente ne bloque ni les commandes ni les autres utilisateurs
        chatQueues.compute(chatId, (id, tail) -> (tail == null ? CompletableFuture.<Void>completedFuture(null) : tail)
                .thenRunAsync(() -> handleWithAgent(message), llmExecutor));
    }

    private boolean handleCommand(Long chatId, Message message, String query) throws TelegramApiException {
        if (query == null) return false;
        String trimmed = query.trim();
        if (trimmed.startsWith("/start")) {
            send(chatId, "Bonjour ! Je suis l'assistant E-Bank.\n"
                    + "• Liez d'abord votre compte : connectez-vous à E-Bank, menu Telegram, générez un code puis envoyez /lier CODE.\n"
                    + "• Déposez une demande : « je veux un crédit de 80000 DH sur 48 mois ».\n"
                    + "• Suivez vos demandes : /demandes, ou « où en est ma demande CR-... ? »");
            return true;
        }
        if (trimmed.toLowerCase().startsWith("/demandes")) {
            send(chatId, creditServiceClient.myRequests(chatId));
            return true;
        }
        if (trimmed.toLowerCase().startsWith("/lier")) {
            String[] parts = trimmed.split("\\s+");
            if (parts.length < 2) {
                send(chatId, "Utilisation : /lier CODE (code généré dans E-Bank, menu Telegram).");
            } else {
                String username = message.getFrom() == null ? null : message.getFrom().getUserName();
                send(chatId, creditServiceClient.linkTelegram(chatId, parts[1], username));
            }
            return true;
        }
        return false;
    }

    private void handleWithAgent(Message message) {
        Long chatId = message.getChatId();
        try {
            String query = message.hasText() ? message.getText() : message.getCaption();
            List<Media> mediaList = new ArrayList<>();

            if (message.hasPhoto()) {
                if (query == null || query.isBlank()) query = "Que vois-tu dans cette image ?";
                // Telegram sends several sizes of the same photo: keep the biggest one
                PhotoSize photo = message.getPhoto().stream()
                        .max(Comparator.comparing(p -> p.getFileSize() == null ? 0 : p.getFileSize()))
                        .orElseThrow();
                File file = telegramClient.execute(new GetFile(photo.getFileId()));
                try (InputStream in = telegramClient.downloadFileAsStream(file)) {
                    mediaList.add(new Media(MimeTypeUtils.IMAGE_JPEG, new ByteArrayResource(in.readAllBytes())));
                }
            }

            if (query == null || query.isBlank()) return;

            // L'identifiant du chat et le message du client sont transmis aux outils par le code (pas par le LLM)
            Map<String, Object> toolContext = Map.of(
                    TelegramToolGuard.CHAT_ID, chatId,
                    TelegramToolGuard.USER_MESSAGE, query);
            String response = aiAgent.chatTelegram(query, mediaList, "telegram-" + chatId, toolContext);
            if (response == null || response.isBlank()) response = "JE NE SAIS PAS";
            send(chatId, response);
        } catch (Exception e) {
            log.error("Error while handling Telegram message", e);
            try {
                send(chatId, "Erreur: " + e.getMessage());
            } catch (TelegramApiException ignored) {
            }
        }
    }

    private void send(Long chatId, String text) throws TelegramApiException {
        for (int i = 0; i < text.length(); i += TELEGRAM_MAX_LENGTH) {
            String part = text.substring(i, Math.min(text.length(), i + TELEGRAM_MAX_LENGTH));
            telegramClient.execute(SendMessage.builder().chatId(chatId).text(part).build());
        }
    }

    @PreDestroy
    public void stop() throws Exception {
        llmExecutor.shutdownNow();
        if (botsApplication != null) botsApplication.close();
    }
}
