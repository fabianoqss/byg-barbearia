package br.com.byg.barbershop.notification.adapters.telegram.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SendMessageRequest(
        @JsonProperty("chat_id") String chatId,
        String text,
        @JsonProperty("link_preview_options") LinkPreviewOptions linkPreviewOptions
) {

    public SendMessageRequest(String chatId, String text) {
        this(chatId, text, new LinkPreviewOptions(true));
    }

    public record LinkPreviewOptions(@JsonProperty("is_disabled") boolean isDisabled) {
    }
}
