package br.com.byg.barbershop.notification.adapters.telegram.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TelegramResponse<T>(boolean ok, T result, String description) {
}
