package br.com.byg.barbershop.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChannelLinkRequestDTO(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}", message = "Código de vínculo inválido.") String token
) {
}
