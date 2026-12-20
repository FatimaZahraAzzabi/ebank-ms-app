package net.fz.ebankbot.telegram;

import lombok.extern.slf4j.Slf4j;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Bot Telegram (long polling). Volontairement NON declare comme bean Spring : il est cree et
 * enregistre par TelegramBotRegistrar, ce qui evite tout double enregistrement avec le starter.
 */
@Slf4j
public class EbankTelegramBot extends TelegramLongPollingBot {

    private final String username;
    private final ChatFlowService flow;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public EbankTelegramBot(String token, String username, ChatFlowService flow) {
        super(token);
        this.username = username;
        this.flow = flow;
    }

    @Override
    public String getBotUsername() {
        return username;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        long chatId = update.getMessage().getChatId(); // identifiant fourni par Telegram, pas par le LLM
        String text = update.getMessage().getText();
        executor.submit(() -> {
            String reply;
            try {
                reply = flow.handle(chatId, text);
            } catch (Exception e) {
                log.error("Erreur de traitement du message (chatId={})", chatId, e);
                reply = "Une erreur est survenue, veuillez reessayer.";
            }
            send(chatId, reply);
        });
    }

    private void send(long chatId, String text) {
        try {
            execute(SendMessage.builder().chatId(String.valueOf(chatId)).text(text).build());
        } catch (TelegramApiException e) {
            log.error("Envoi Telegram impossible (chatId={}) : {}", chatId, e.getMessage());
        }
    }
}
