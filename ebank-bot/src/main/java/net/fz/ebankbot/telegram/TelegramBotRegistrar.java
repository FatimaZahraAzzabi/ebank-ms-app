package net.fz.ebankbot.telegram;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Slf4j
@Component
public class TelegramBotRegistrar {

    private final String token;
    private final String username;
    private final ChatFlowService flow;

    public TelegramBotRegistrar(@Value("${telegram.bot.token:}") String token,
                                @Value("${telegram.bot.username:EbankDemoBot}") String username,
                                ChatFlowService flow) {
        this.token = token;
        this.username = username;
        this.flow = flow;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void register() throws Exception {
        if (token == null || token.isBlank()) {
            log.warn("TELEGRAM_BOT_TOKEN absent : le bot Telegram n'est pas demarre");
            return;
        }
        new TelegramBotsApi(DefaultBotSession.class).registerBot(new EbankTelegramBot(token, username, flow));
        log.info("Bot Telegram @{} demarre (long polling)", username);
    }
}
