package br.com.byg.barbershop.notification.config;

import br.com.byg.barbershop.notification.adapters.logging.LoggingMessageSender;
import br.com.byg.barbershop.notification.adapters.telegram.TelegramBot;
import br.com.byg.barbershop.notification.adapters.telegram.TelegramClient;
import br.com.byg.barbershop.notification.adapters.telegram.TelegramMessageSender;
import br.com.byg.barbershop.notification.ports.MessageSender;
import br.com.byg.barbershop.notification.services.ChannelLinkService;
import br.com.byg.barbershop.notification.services.MessageTemplates;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class TelegramConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT_MARGIN = Duration.ofSeconds(10);

    @Bean
    @ConditionalOnBooleanProperty("byg.notification.telegram.enabled")
    TelegramClient telegramClient(NotificationProperties properties) {
        NotificationProperties.Telegram telegram = properties.telegram();
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(telegram.pollTimeout().plus(READ_TIMEOUT_MARGIN));
        return new TelegramClient(RestClient.builder().requestFactory(requestFactory), telegram);
    }

    @Bean
    @ConditionalOnBooleanProperty("byg.notification.telegram.enabled")
    MessageSender telegramMessageSender(TelegramClient telegramClient) {
        return new TelegramMessageSender(telegramClient);
    }

    @Bean
    @ConditionalOnBooleanProperty("byg.notification.telegram.enabled")
    TelegramBot telegramBot(TelegramClient telegramClient, ChannelLinkService channelLinkService,
                            MessageTemplates messageTemplates, NotificationProperties properties) {
        return new TelegramBot(telegramClient, channelLinkService, messageTemplates, properties);
    }

    @Bean
    @ConditionalOnBooleanProperty(name = "byg.notification.telegram.enabled", havingValue = false, matchIfMissing = true)
    MessageSender loggingMessageSender() {
        return new LoggingMessageSender();
    }
}
