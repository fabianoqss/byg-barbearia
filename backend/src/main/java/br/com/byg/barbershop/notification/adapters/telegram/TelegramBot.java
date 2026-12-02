package br.com.byg.barbershop.notification.adapters.telegram;

import br.com.byg.barbershop.notification.adapters.telegram.dto.TelegramUpdate;
import br.com.byg.barbershop.notification.config.NotificationProperties;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.exceptions.MessageDeliveryException;
import br.com.byg.barbershop.notification.services.ChannelLinkService;
import br.com.byg.barbershop.notification.services.MessageTemplates;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;

@Slf4j
public class TelegramBot {

    private final TelegramClient telegramClient;
    private final ChannelLinkService channelLinkService;
    private final MessageTemplates messageTemplates;
    private final long pollTimeoutSeconds;
    private long nextOffset;

    public TelegramBot(TelegramClient telegramClient, ChannelLinkService channelLinkService,
                       MessageTemplates messageTemplates, NotificationProperties properties) {
        this.telegramClient = telegramClient;
        this.channelLinkService = channelLinkService;
        this.messageTemplates = messageTemplates;
        this.pollTimeoutSeconds = properties.telegram().pollTimeout().toSeconds();
    }

    @Scheduled(fixedDelay = 1000)
    public void poll() {
        try {
            for (TelegramUpdate update : telegramClient.getUpdates(nextOffset, pollTimeoutSeconds)) {
                nextOffset = Math.max(nextOffset, update.updateId() + 1);
                handle(update);
            }
        } catch (MessageDeliveryException ex) {
            log.warn("Telegram polling failed: {}", ex.getMessage());
        }
    }

    void handle(TelegramUpdate update) {
        TelegramUpdate.Message message = update.message();
        if (message == null || message.chat() == null || !message.chat().isPrivate()) {
            return;
        }
        String chatId = Long.toString(message.chat().id());
        String rawToken = channelLinkService.issueToken(Channel.TELEGRAM, chatId);
        try {
            telegramClient.sendMessage(chatId, messageTemplates.welcome(rawToken));
        } catch (MessageDeliveryException ex) {
            log.warn("Telegram reply to update {} failed: {}", update.updateId(), ex.getMessage());
        }
    }

    long nextOffset() {
        return nextOffset;
    }
}
