package br.com.byg.barbershop.appointment.repositories;

import br.com.byg.barbershop.appointment.entities.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
}
