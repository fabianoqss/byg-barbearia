package br.com.byg.barbershop.appointment.repositories;

import br.com.byg.barbershop.appointment.entities.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("select a from Appointment a join fetch a.barber where a.customer.id = :customerId order by a.startAt desc")
    List<Appointment> findAllByCustomerIdWithBarber(Long customerId);
}
