package br.com.byg.barbershop.appointment.services;

import br.com.byg.barbershop.appointment.dto.request.AppointmentRequestDTO;
import br.com.byg.barbershop.appointment.dto.response.AppointmentResponseDTO;
import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.appointment.enums.AppointmentStatus;
import br.com.byg.barbershop.appointment.events.AppointmentCancelled;
import br.com.byg.barbershop.appointment.events.AppointmentCreated;
import br.com.byg.barbershop.appointment.repositories.AppointmentRepository;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.common.exceptions.BusinessRuleException;
import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.customer.repositories.CustomerRepository;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.offering.repositories.OfferingRepository;
import br.com.byg.barbershop.security.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");
    private static final OffsetDateTime START = OffsetDateTime.of(2026, 12, 10, 10, 0, 0, 0, ZoneOffset.ofHours(-3));

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private BarberRepository barberRepository;

    @Mock
    private OfferingRepository offeringRepository;

    @Mock
    private BusinessHoursService businessHoursService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private AppointmentService appointmentService;

    private final Customer customer = new Customer(7L, "Ana", "ana@example.com", "11910000001", "{bcrypt}hash");
    private final Barber barber = new Barber(1L, "Rafael", "rafael@example.com", "11900000001", "52998224725",
            LocalDate.of(1988, 3, 14), "{bcrypt}hash");
    private final Offering haircut = new Offering(2L, "Corte", 30, new BigDecimal("45.00"), true);

    @BeforeEach
    void setUp() {
        appointmentService = new AppointmentService(appointmentRepository, customerRepository, barberRepository,
                offeringRepository, businessHoursService, eventPublisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldScheduleAppointmentWithSnapshotAndEndFromDuration() {
        givenCustomerBarberAndOffering(haircut);

        AppointmentResponseDTO response = appointmentService.createAppointment(7L, request());

        assertThat(response.barberId()).isEqualTo(1L);
        assertThat(response.barberName()).isEqualTo("Rafael");
        assertThat(response.offeringName()).isEqualTo("Corte");
        assertThat(response.price()).isEqualByComparingTo("45.00");
        assertThat(response.startAt()).isEqualTo(Instant.parse("2026-12-10T13:00:00Z"));
        assertThat(response.endAt()).isEqualTo(Instant.parse("2026-12-10T13:30:00Z"));
        assertThat(response.status()).isEqualTo(AppointmentStatus.SCHEDULED);
        then(appointmentRepository).should().saveAndFlush(any(Appointment.class));
        then(eventPublisher).should().publishEvent(new AppointmentCreated(null, 7L, "Ana", 1L, "Rafael", "Corte",
                Instant.parse("2026-12-10T13:00:00Z"), Instant.parse("2026-12-10T13:30:00Z")));
    }

    @Test
    void shouldThrowNotFoundWhenBarberDoesNotExist() {
        given(customerRepository.findByIdForUpdate(7L)).willReturn(Optional.of(customer));
        given(barberRepository.findByIdForUpdate(1L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.createAppointment(7L, request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Barbeiro não encontrado.");
        then(appointmentRepository).should(never()).saveAndFlush(any());
    }

    @Test
    void shouldThrowNotFoundWhenOfferingIsInactive() {
        givenCustomerBarberAndOffering(new Offering(2L, "Corte", 30, new BigDecimal("45.00"), false));

        assertThatThrownBy(() -> appointmentService.createAppointment(7L, request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Serviço não encontrado.");
        then(appointmentRepository).should(never()).saveAndFlush(any());
    }

    @Test
    void shouldRejectStartOutsideBusinessHours() {
        given(customerRepository.findByIdForUpdate(7L)).willReturn(Optional.of(customer));
        given(barberRepository.findByIdForUpdate(1L)).willReturn(Optional.of(barber));
        given(offeringRepository.findById(2L)).willReturn(Optional.of(haircut));
        given(businessHoursService.isBookable(START.toInstant(), 30)).willReturn(false);

        assertThatThrownBy(() -> appointmentService.createAppointment(7L, request()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Horário fora do expediente da barbearia.");
        then(appointmentRepository).should(never()).saveAndFlush(any());
    }

    @Test
    void shouldListBarberAppointmentsOfTheDayInTheShopTimeZone() {
        Instant dayStart = Instant.parse("2026-12-10T03:00:00Z");
        Instant nextDayStart = Instant.parse("2026-12-11T03:00:00Z");
        given(businessHoursService.startOfDay(LocalDate.of(2026, 12, 10))).willReturn(dayStart);
        given(businessHoursService.startOfDay(LocalDate.of(2026, 12, 11))).willReturn(nextDayStart);
        given(appointmentRepository.findAllByBarberIdStartingBetween(1L, dayStart, nextDayStart))
                .willReturn(List.of(scheduled(START)));

        assertThat(appointmentService.listBarberAppointments(1L, LocalDate.of(2026, 12, 10)))
                .singleElement()
                .satisfies(appointment -> {
                    assertThat(appointment.customerName()).isEqualTo("Ana");
                    assertThat(appointment.customerPhone()).isEqualTo("11910000001");
                });
    }

    @Test
    void shouldThrowConflictWhenBarberSlotIsTaken() {
        givenCustomerBarberAndOffering(haircut);
        given(appointmentRepository.saveAndFlush(any(Appointment.class)))
                .willThrow(violation("ex_appointment_barber_overlap"));

        assertThatThrownBy(() -> appointmentService.createAppointment(7L, request()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Esse horário não está mais disponível com esse barbeiro.");
        then(eventPublisher).shouldHaveNoInteractions();
    }

    @Test
    void shouldThrowConflictWhenCustomerAlreadyHasAppointmentAtThatTime() {
        givenCustomerBarberAndOffering(haircut);
        given(appointmentRepository.saveAndFlush(any(Appointment.class)))
                .willThrow(violation("ex_appointment_customer_overlap"));

        assertThatThrownBy(() -> appointmentService.createAppointment(7L, request()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Você já tem um agendamento nesse horário.");
    }

    @Test
    void shouldRethrowUnrelatedIntegrityViolation() {
        givenCustomerBarberAndOffering(haircut);
        DataIntegrityViolationException unrelated = violation("fk_appointment_customer");
        given(appointmentRepository.saveAndFlush(any(Appointment.class))).willThrow(unrelated);

        assertThatThrownBy(() -> appointmentService.createAppointment(7L, request()))
                .isSameAs(unrelated);
    }

    @Test
    void shouldListCustomerAppointments() {
        given(appointmentRepository.findAllByCustomerIdWithBarber(7L)).willReturn(List.of(scheduled(START)));

        assertThat(appointmentService.listCustomerAppointments(7L))
                .singleElement()
                .satisfies(appointment -> assertThat(appointment.barberName()).isEqualTo("Rafael"));
    }

    @Test
    void shouldCancelWhenCustomerOwnsTheAppointment() {
        Appointment appointment = scheduled(START);
        given(appointmentRepository.findById(10L)).willReturn(Optional.of(appointment));

        appointmentService.cancelAppointment(7L, Role.CUSTOMER, 10L);

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(appointment.getCancelledAt()).isEqualTo(NOW);
    }

    @Test
    void shouldCancelWhenBarberCancelsAnyAppointment() {
        Appointment appointment = scheduled(START);
        given(appointmentRepository.findById(10L)).willReturn(Optional.of(appointment));

        appointmentService.cancelAppointment(1L, Role.BARBER, 10L);

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        then(eventPublisher).should().publishEvent(new AppointmentCancelled(null, 7L, "Ana", 1L, "Rafael", "Corte",
                START.toInstant(), Role.BARBER));
    }

    @Test
    void shouldThrowNotFoundWhenAnotherCustomerTriesToCancel() {
        Appointment appointment = scheduled(START);
        given(appointmentRepository.findById(10L)).willReturn(Optional.of(appointment));

        assertThatThrownBy(() -> appointmentService.cancelAppointment(99L, Role.CUSTOMER, 10L))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
    }

    @Test
    void shouldThrowConflictWhenAppointmentAlreadyStarted() {
        Appointment appointment = scheduled(OffsetDateTime.ofInstant(NOW.minusSeconds(60), ZoneOffset.UTC));
        given(appointmentRepository.findById(10L)).willReturn(Optional.of(appointment));

        assertThatThrownBy(() -> appointmentService.cancelAppointment(7L, Role.CUSTOMER, 10L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Não é possível cancelar um agendamento que já começou.");
    }

    @Test
    void shouldKeepCancellationUnchangedWhenAlreadyCancelled() {
        Appointment appointment = scheduled(START);
        Instant firstCancellation = NOW.minusSeconds(3600);
        appointment.cancel(firstCancellation);
        given(appointmentRepository.findById(10L)).willReturn(Optional.of(appointment));

        appointmentService.cancelAppointment(7L, Role.CUSTOMER, 10L);

        assertThat(appointment.getCancelledAt()).isEqualTo(firstCancellation);
        then(eventPublisher).shouldHaveNoInteractions();
    }

    private Appointment scheduled(OffsetDateTime startAt) {
        return Appointment.schedule(customer, barber, haircut, startAt.toInstant(), NOW.minusSeconds(86_400));
    }

    private void givenCustomerBarberAndOffering(Offering offering) {
        given(customerRepository.findByIdForUpdate(7L)).willReturn(Optional.of(customer));
        given(barberRepository.findByIdForUpdate(1L)).willReturn(Optional.of(barber));
        given(offeringRepository.findById(2L)).willReturn(Optional.of(offering));
        if (offering.isActive()) {
            given(businessHoursService.isBookable(START.toInstant(), offering.getDurationMinutes())).willReturn(true);
        }
    }

    private static AppointmentRequestDTO request() {
        return new AppointmentRequestDTO(1L, 2L, START);
    }

    private static DataIntegrityViolationException violation(String constraint) {
        return new DataIntegrityViolationException("could not execute statement",
                new SQLException("ERROR: conflicting key value violates exclusion constraint \"" + constraint + "\""));
    }
}
