package br.com.byg.barbershop.appointment.dto.response;

import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.appointment.enums.AppointmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record AppointmentResponseDTO(
        Long id,
        Long barberId,
        String barberName,
        String offeringName,
        BigDecimal price,
        Instant startAt,
        Instant endAt,
        AppointmentStatus status
) {
    public AppointmentResponseDTO(Appointment appointment) {
        this(
                appointment.getId(),
                appointment.getBarber().getId(),
                appointment.getBarber().getName(),
                appointment.getOfferingName(),
                appointment.getPrice(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getStatus()
        );
    }
}
