package br.com.byg.barbershop.notification.adapters.telegram;

import br.com.byg.barbershop.notification.adapters.telegram.dto.SendMessageRequest;
import br.com.byg.barbershop.notification.adapters.telegram.dto.TelegramResponse;
import br.com.byg.barbershop.notification.adapters.telegram.dto.TelegramUpdate;
import br.com.byg.barbershop.notification.config.NotificationProperties;
import br.com.byg.barbershop.notification.exceptions.MessageDeliveryException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.function.Supplier;

public class TelegramClient {

    private static final String MASK = "****";

    private final RestClient restClient;
    private final String botToken;

    public TelegramClient(RestClient.Builder builder, NotificationProperties.Telegram properties) {
        this.botToken = properties.botToken();
        this.restClient = builder
                .baseUrl(properties.apiUrl() + "/bot" + botToken)
                .build();
    }

    public void sendMessage(String chatId, String text) {
        TelegramResponse<Object> response = call(() -> restClient.post()
                .uri("/sendMessage")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new SendMessageRequest(chatId, text))
                .retrieve()
                .body(new ParameterizedTypeReference<TelegramResponse<Object>>() {
                }));
        requireOk(response);
    }

    public List<TelegramUpdate> getUpdates(long offset, long timeoutSeconds) {
        TelegramResponse<List<TelegramUpdate>> response = call(() -> restClient.get()
                .uri(uri -> uri.path("/getUpdates")
                        .queryParam("offset", offset)
                        .queryParam("timeout", timeoutSeconds)
                        .queryParam("allowed_updates", "[\"message\"]")
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<TelegramResponse<List<TelegramUpdate>>>() {
                }));
        requireOk(response);
        return response.result() == null ? List.of() : response.result();
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientException ex) {
            throw new MessageDeliveryException(sanitize(ex.getMessage()));
        }
    }

    private void requireOk(TelegramResponse<?> response) {
        if (response == null || !response.ok()) {
            String description = response == null ? "empty response" : response.description();
            throw new MessageDeliveryException("Telegram API error: " + sanitize(description));
        }
    }

    String sanitize(String message) {
        if (message == null) {
            return "unknown error";
        }
        return message.replace(botToken, MASK);
    }
}
