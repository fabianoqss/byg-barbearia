package br.com.byg.barbershop.appointment.events;

import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.security.enums.Role;

import java.time.Instant;

public record AppointmentCancelled(
        Long appointmentId,
        Long customerId,
        String customerName,
        Long barberId,
        String barberName,
        String offeringName,
        Instant startAt,
        Role cancelledBy
) {
    public static AppointmentCancelled of(Appointment appointment, Role cancelledBy) {
        return new AppointmentCancelled(
                appointment.getId(),
                appointment.getCustomer().getId(),
                appointment.getCustomer().getName(),
                appointment.getBarber().getId(),
                appointment.getBarber().getName(),
                appointment.getOfferingName(),
                appointment.getStartAt(),
                cancelledBy
        );
    }
}
