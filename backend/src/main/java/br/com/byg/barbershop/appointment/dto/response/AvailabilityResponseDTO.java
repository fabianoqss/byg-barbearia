package br.com.byg.barbershop.appointment.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record AvailabilityResponseDTO(
        LocalDate date,
        Long barberId,
        Long offeringId,
        List<Slot> slots
) {

    public record Slot(OffsetDateTime startAt, String time) {
    }
}
