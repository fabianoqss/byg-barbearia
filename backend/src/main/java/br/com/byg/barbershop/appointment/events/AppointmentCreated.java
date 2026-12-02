package br.com.byg.barbershop.appointment.events;

import br.com.byg.barbershop.appointment.entities.Appointment;

import java.time.Instant;

public record AppointmentCreated(
        Long appointmentId,
        Long customerId,
        String customerName,
        Long barberId,
        String barberName,
        String offeringName,
        Instant startAt,
        Instant endAt
) {
    public static AppointmentCreated of(Appointment appointment) {
        return new AppointmentCreated(
                appointment.getId(),
                appointment.getCustomer().getId(),
                appointment.getCustomer().getName(),
                appointment.getBarber().getId(),
                appointment.getBarber().getName(),
                appointment.getOfferingName(),
                appointment.getStartAt(),
                appointment.getEndAt()
        );
    }
}
