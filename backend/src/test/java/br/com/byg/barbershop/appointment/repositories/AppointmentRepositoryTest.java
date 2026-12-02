package br.com.byg.barbershop.appointment.repositories;

import br.com.byg.barbershop.TestcontainersConfiguration;
import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.offering.entities.Offering;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = NONE)
class AppointmentRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");
    private static final Instant TEN_AM = Instant.parse("2026-12-10T13:00:00Z");

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Customer ana;
    private Customer bruno;
    private Barber rafael;
    private Barber lucas;
    private Offering haircut;
    private Offering haircutAndBeard;

    @BeforeEach
    void setUp() {
        ana = entityManager.persist(new Customer(null, "Ana", "ana@example.com", "11910000001", "{bcrypt}hash"));
        bruno = entityManager.persist(new Customer(null, "Bruno", "bruno@example.com", "11910000002", "{bcrypt}hash"));
        rafael = entityManager.persist(new Barber(null, "Rafael", "rafael@example.com", "11900000001",
                "52998224725", LocalDate.of(1988, 3, 14), "{bcrypt}hash"));
        lucas = entityManager.persist(new Barber(null, "Lucas", "lucas@example.com", "11900000002",
                "11144477735", LocalDate.of(1992, 7, 22), "{bcrypt}hash"));
        haircut = entityManager.persist(new Offering(null, "Corte", 30, new BigDecimal("45.00"), true));
        haircutAndBeard = entityManager.persist(new Offering(null, "Cabelo + Barba", 60, new BigDecimal("70.00"), true));
    }

    @Test
    void shouldPersistSnapshotOfOfferingAndComputeEndFromDuration() {
        Appointment saved = appointmentRepository.saveAndFlush(schedule(ana, rafael, TEN_AM));

        assertThat(saved.getOfferingName()).isEqualTo("Corte");
        assertThat(saved.getPrice()).isEqualByComparingTo("45.00");
        assertThat(saved.getEndAt()).isEqualTo(TEN_AM.plusSeconds(30 * 60));
    }

    @Test
    void shouldRejectOverlappingAppointmentsForTheSameBarber() {
        appointmentRepository.saveAndFlush(schedule(ana, rafael, TEN_AM));

        assertThatThrownBy(() -> appointmentRepository.saveAndFlush(schedule(bruno, rafael, TEN_AM.plusSeconds(15 * 60))))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_appointment_barber_overlap");
    }

    @Test
    void shouldRejectOverlappingAppointmentsForTheSameCustomer() {
        appointmentRepository.saveAndFlush(schedule(ana, rafael, TEN_AM));

        assertThatThrownBy(() -> appointmentRepository.saveAndFlush(schedule(ana, lucas, TEN_AM.plusSeconds(15 * 60))))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_appointment_customer_overlap");
    }

    @Test
    void shouldAllowBackToBackAppointmentsForTheSameBarber() {
        appointmentRepository.saveAndFlush(schedule(ana, rafael, TEN_AM));

        Appointment next = appointmentRepository.saveAndFlush(schedule(bruno, rafael, TEN_AM.plusSeconds(30 * 60)));

        assertThat(next.getId()).isNotNull();
    }

    @Test
    void shouldAllowSameTimeWithDifferentBarbersAndCustomers() {
        appointmentRepository.saveAndFlush(schedule(ana, rafael, TEN_AM));

        Appointment other = appointmentRepository.saveAndFlush(schedule(bruno, lucas, TEN_AM));

        assertThat(other.getId()).isNotNull();
    }

    @Test
    void shouldReleaseTheSlotWhenAppointmentIsCancelled() {
        Appointment first = appointmentRepository.saveAndFlush(schedule(ana, rafael, TEN_AM));
        first.cancel(NOW);
        appointmentRepository.saveAndFlush(first);

        Appointment rebooked = appointmentRepository.saveAndFlush(schedule(bruno, rafael, TEN_AM));

        assertThat(rebooked.getId()).isNotNull();
    }

    @Test
    void shouldListCustomerAppointmentsNewestFirstWithBarberLoaded() {
        appointmentRepository.saveAndFlush(schedule(ana, rafael, TEN_AM));
        appointmentRepository.saveAndFlush(schedule(ana, lucas, TEN_AM.plusSeconds(3600)));
        appointmentRepository.saveAndFlush(schedule(bruno, rafael, TEN_AM.plusSeconds(7200)));
        entityManager.clear();

        var appointments = appointmentRepository.findAllByCustomerIdWithBarber(ana.getId());

        assertThat(appointments)
                .extracting(appointment -> appointment.getBarber().getName())
                .containsExactly("Lucas", "Rafael");
    }

    @Test
    void shouldBlockTheWholeDurationOfAOneHourOffering() {
        Instant threePm = Instant.parse("2026-12-10T18:00:00Z");
        appointmentRepository.saveAndFlush(Appointment.schedule(ana, rafael, haircutAndBeard, threePm, NOW));

        assertThatThrownBy(() -> appointmentRepository.saveAndFlush(schedule(bruno, rafael, threePm.plusSeconds(30 * 60))))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_appointment_barber_overlap");
    }

    @Test
    void shouldAllowTheNextAppointmentRightAfterAOneHourOffering() {
        Instant threePm = Instant.parse("2026-12-10T18:00:00Z");
        appointmentRepository.saveAndFlush(Appointment.schedule(ana, rafael, haircutAndBeard, threePm, NOW));

        Appointment fourPm = appointmentRepository.saveAndFlush(schedule(bruno, rafael, threePm.plusSeconds(60 * 60)));

        assertThat(fourPm.getId()).isNotNull();
    }

    private Appointment schedule(Customer customer, Barber barber, Instant startAt) {
        return Appointment.schedule(customer, barber, haircut, startAt, NOW);
    }
}
