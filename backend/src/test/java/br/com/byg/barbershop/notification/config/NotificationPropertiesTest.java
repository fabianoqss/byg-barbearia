package br.com.byg.barbershop.notification.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.time.Duration;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.PROPERTIES;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.SITE_URL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class NotificationPropertiesTest {

    private static final URI API_URL = URI.create("https://api.telegram.example");
    private static final Duration POLL_TIMEOUT = Duration.ofSeconds(25);

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void shouldRequireABotTokenWhenTelegramIsEnabled(String token) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new NotificationProperties.Telegram(true, token, API_URL, POLL_TIMEOUT))
                .withMessageContaining("bot-token is required");
    }

    @Test
    void shouldMaskTheBotTokenInBothPropertyRecords() {
        String token = "12345:secret-bot-token";
        NotificationProperties.Telegram telegram = new NotificationProperties.Telegram(true, token, API_URL,
                POLL_TIMEOUT);
        NotificationProperties properties = properties(SITE_URL, telegram);

        assertThat(telegram.toString()).contains("botToken=****").doesNotContain(token);
        assertThat(properties.toString()).contains("botToken=****").doesNotContain(token);
    }

    @Test
    void shouldRemoveTrailingSlashesFromTheSiteUrl() {
        assertThat(properties(SITE_URL + "/book///", PROPERTIES.telegram()).siteUrl()).isEqualTo(SITE_URL + "/book");
    }

    private static NotificationProperties properties(String siteUrl, NotificationProperties.Telegram telegram) {
        return new NotificationProperties(siteUrl, PROPERTIES.reminderBefore(), PROPERTIES.linkTokenTtl(),
                PROPERTIES.maxAttempts(), PROPERTIES.retryDelay(), telegram);
    }
}
