package br.com.byg.barbershop.notification.fixtures;

import br.com.byg.barbershop.notification.config.NotificationProperties;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

public final class NotificationFixtures {

    public static final Instant NOW = Instant.parse("2026-12-02T15:00:00Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    public static final String SITE_URL = "https://barbershop.example";
    public static final NotificationProperties PROPERTIES = new NotificationProperties(SITE_URL,
            Duration.ofHours(1), Duration.ofDays(1), 3, Duration.ofMinutes(1),
            new NotificationProperties.Telegram(false, null, URI.create("https://api.telegram.example"),
                    Duration.ofSeconds(25)));

    private NotificationFixtures() {
    }
}
