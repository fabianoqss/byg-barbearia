package br.com.byg.barbershop.appointment.entities;

import br.com.byg.barbershop.appointment.enums.AppointmentStatus;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.offering.entities.Offering;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barber_id")
    private Barber barber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offering_id")
    private Offering offering;

    private String offeringName;
    private BigDecimal price;
    private Instant startAt;
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    private AppointmentStatus status;

    private Instant createdAt;
    private Instant cancelledAt;

    public static Appointment schedule(Customer customer, Barber barber, Offering offering, Instant startAt,
                                       Instant now) {
        Appointment appointment = new Appointment();
        appointment.customer = customer;
        appointment.barber = barber;
        appointment.offering = offering;
        appointment.offeringName = offering.getName();
        appointment.price = offering.getPrice();
        appointment.startAt = startAt;
        appointment.endAt = startAt.plus(Duration.ofMinutes(offering.getDurationMinutes()));
        appointment.status = AppointmentStatus.SCHEDULED;
        appointment.createdAt = now;
        return appointment;
    }

    public void cancel(Instant now) {
        status = AppointmentStatus.CANCELLED;
        cancelledAt = now;
    }

    public boolean isScheduled() {
        return status == AppointmentStatus.SCHEDULED;
    }
}
