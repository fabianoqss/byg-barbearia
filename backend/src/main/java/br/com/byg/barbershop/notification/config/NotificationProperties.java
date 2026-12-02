package br.com.byg.barbershop.notification.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

@Validated
@ConfigurationProperties("byg.notification")
public record NotificationProperties(
        @NotBlank String siteUrl,
        @NotNull Duration reminderBefore,
        @NotNull Duration linkTokenTtl,
        @Min(1) int maxAttempts,
        @NotNull Duration retryDelay,
        @Valid @NotNull Telegram telegram
) {

    public NotificationProperties {
        siteUrl = siteUrl == null ? null : siteUrl.replaceAll("/+$", "");
    }

    public record Telegram(
            boolean enabled,
            String botToken,
            @NotNull URI apiUrl,
            @NotNull Duration pollTimeout
    ) {

        public Telegram {
            if (enabled && (botToken == null || botToken.isBlank())) {
                throw new IllegalArgumentException(
                        "byg.notification.telegram.bot-token is required when Telegram is enabled");
            }
        }

        @Override
        public String toString() {
            return "Telegram[enabled=" + enabled + ", apiUrl=" + apiUrl + ", botToken=****]";
        }
    }
}
