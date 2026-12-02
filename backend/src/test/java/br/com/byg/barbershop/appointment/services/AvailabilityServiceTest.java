package br.com.byg.barbershop.appointment.services;

import br.com.byg.barbershop.appointment.dto.response.AvailabilityResponseDTO;
import br.com.byg.barbershop.appointment.dto.response.AvailabilityResponseDTO.Slot;
import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures;
import br.com.byg.barbershop.appointment.repositories.AppointmentRepository;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.offering.repositories.OfferingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures.THURSDAY;
import static br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures.WEDNESDAY_NOON;
import static br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures.at;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    private static final Offering HAIRCUT = new Offering(1L, "Cabelo", 30, new BigDecimal("40.00"), true);
    private static final Offering HAIRCUT_AND_BEARD = new Offering(3L, "Cabelo + Barba", 60, new BigDecimal("65.00"), true);

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private BarberRepository barberRepository;

    @Mock
    private OfferingRepository offeringRepository;

    private AvailabilityService availabilityService;

    private final Customer customer = new Customer(7L, "Ana", "ana@example.com", "11910000001", "{bcrypt}hash");
    private final Barber barber = new Barber(1L, "Rafael", "rafael@example.com", "11900000001", "52998224725",
            LocalDate.of(1988, 3, 14), "{bcrypt}hash");

    @BeforeEach
    void setUp() {
        availabilityService = new AvailabilityService(BusinessHoursFixtures.service(WEDNESDAY_NOON),
                appointmentRepository, barberRepository, offeringRepository);
    }

    @Test
    void shouldMakeFourPmTheNextOneHourSlotAfterAThreePmHaircutAndBeard() {
        givenBookedAtThreePm();
        given(offeringRepository.findById(3L)).willReturn(Optional.of(HAIRCUT_AND_BEARD));

        List<String> times = times(availabilityService.findAvailability(1L, THURSDAY, 3L));

        assertThat(times).doesNotContain("14:30", "15:00", "15:30").contains("14:00", "16:00");
    }

    @Test
    void shouldKeepHalfHourSlotRightBeforeTheBookedAppointment() {
        givenBookedAtThreePm();
        given(offeringRepository.findById(1L)).willReturn(Optional.of(HAIRCUT));

        List<String> times = times(availabilityService.findAvailability(1L, THURSDAY, 1L));

        assertThat(times).contains("14:30", "16:00").doesNotContain("15:00", "15:30");
    }

    @Test
    void shouldReturnSlotsWithOffsetInTheShopTimeZone() {
        given(barberRepository.existsById(1L)).willReturn(true);
        given(offeringRepository.findById(1L)).willReturn(Optional.of(HAIRCUT));
        given(appointmentRepository.findScheduledByBarberOverlapping(eq(1L), any(), any())).willReturn(List.of());

        Slot first = availabilityService.findAvailability(1L, THURSDAY, 1L).slots().getFirst();

        assertThat(first.time()).isEqualTo("08:00");
        assertThat(first.startAt()).hasToString("2026-12-03T08:00-03:00");
    }

    @Test
    void shouldReturnEmptySlotsOnClosedDayWithoutQueryingAppointments() {
        given(barberRepository.existsById(1L)).willReturn(true);
        given(offeringRepository.findById(1L)).willReturn(Optional.of(HAIRCUT));

        assertThat(availabilityService.findAvailability(1L, LocalDate.of(2026, 12, 6), 1L).slots()).isEmpty();
    }

    @Test
    void shouldThrowNotFoundForUnknownBarber() {
        given(barberRepository.existsById(9L)).willReturn(false);

        assertThatThrownBy(() -> availabilityService.findAvailability(9L, THURSDAY, 1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldThrowNotFoundForInactiveOffering() {
        given(barberRepository.existsById(1L)).willReturn(true);
        given(offeringRepository.findById(1L))
                .willReturn(Optional.of(new Offering(1L, "Cabelo", 30, new BigDecimal("40.00"), false)));

        assertThatThrownBy(() -> availabilityService.findAvailability(1L, THURSDAY, 1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private void givenBookedAtThreePm() {
        given(barberRepository.existsById(1L)).willReturn(true);
        Appointment booked = Appointment.schedule(customer, barber, HAIRCUT_AND_BEARD, at(THURSDAY, "15:00"),
                WEDNESDAY_NOON);
        given(appointmentRepository.findScheduledByBarberOverlapping(eq(1L), any(), any())).willReturn(List.of(booked));
    }

    private static List<String> times(AvailabilityResponseDTO availability) {
        return availability.slots().stream().map(Slot::time).toList();
    }
}
