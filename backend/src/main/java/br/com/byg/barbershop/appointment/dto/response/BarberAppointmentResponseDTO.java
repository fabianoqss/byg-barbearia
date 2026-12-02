package br.com.byg.barbershop.appointment.dto.response;

import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.appointment.enums.AppointmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record BarberAppointmentResponseDTO(
        Long id,
        String customerName,
        String customerPhone,
        String offeringName,
        BigDecimal price,
        Instant startAt,
        Instant endAt,
        AppointmentStatus status
) {
    public BarberAppointmentResponseDTO(Appointment appointment) {
        this(
                appointment.getId(),
                appointment.getCustomer().getName(),
                appointment.getCustomer().getPhone(),
                appointment.getOfferingName(),
                appointment.getPrice(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getStatus()
        );
    }
}
