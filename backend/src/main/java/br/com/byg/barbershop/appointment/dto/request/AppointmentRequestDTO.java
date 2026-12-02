package br.com.byg.barbershop.appointment.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record AppointmentRequestDTO(
        @NotNull(message = "O barbeiro é obrigatório.")
        Long barberId,

        @NotNull(message = "O serviço é obrigatório.")
        Long offeringId,

        @NotNull(message = "O horário é obrigatório.")
        @Future(message = "O horário deve estar no futuro.")
        OffsetDateTime startAt
) {
}
