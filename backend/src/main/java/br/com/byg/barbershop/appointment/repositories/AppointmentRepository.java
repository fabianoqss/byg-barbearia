package br.com.byg.barbershop.appointment.repositories;

import br.com.byg.barbershop.appointment.entities.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("select a from Appointment a join fetch a.barber where a.customer.id = :customerId order by a.startAt desc")
    List<Appointment> findAllByCustomerIdWithBarber(Long customerId);

    @Query("""
            select a from Appointment a
            where a.barber.id = :barberId
              and a.status = br.com.byg.barbershop.appointment.enums.AppointmentStatus.SCHEDULED
              and a.startAt < :to and a.endAt > :from
            """)
    List<Appointment> findScheduledByBarberOverlapping(Long barberId, Instant from, Instant to);

    @Query("""
            select a from Appointment a join fetch a.customer
            where a.barber.id = :barberId and a.startAt >= :from and a.startAt < :to
            order by a.startAt
            """)
    List<Appointment> findAllByBarberIdStartingBetween(Long barberId, Instant from, Instant to);
}
