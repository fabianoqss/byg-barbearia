package br.com.byg.barbershop.appointment.services;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures.SATURDAY;
import static br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures.THURSDAY;
import static br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures.WEDNESDAY_NOON;
import static br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures.at;
import static br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures.service;
import static org.assertj.core.api.Assertions.assertThat;

class BusinessHoursServiceTest {

    @Test
    void shouldOfferHalfHourSlotsAroundTheLunchBreak() {
        assertThat(times(service(WEDNESDAY_NOON).candidateStarts(THURSDAY, 30))).containsExactly(
                "08:00", "08:30", "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
                "13:00", "13:30", "14:00", "14:30", "15:00", "15:30", "16:00", "16:30", "17:00", "17:30");
    }

    @Test
    void shouldOnlyOfferStartsWhereTheWholeOneHourServiceFits() {
        assertThat(times(service(WEDNESDAY_NOON).candidateStarts(THURSDAY, 60))).containsExactly(
                "08:00", "08:30", "09:00", "09:30", "10:00", "10:30", "11:00",
                "13:00", "13:30", "14:00", "14:30", "15:00", "15:30", "16:00", "16:30", "17:00");
    }

    @Test
    void shouldOfferNothingOnClosedDays() {
        assertThat(service(WEDNESDAY_NOON).candidateStarts(SATURDAY, 30)).isEmpty();
    }

    @Test
    void shouldSkipStartsThatAlreadyPassedToday() {
        Instant thursdayAtTwoFifteenPm = Instant.parse("2026-12-03T17:15:00Z");

        assertThat(times(service(thursdayAtTwoFifteenPm).candidateStarts(THURSDAY, 30)))
                .containsExactly("14:30", "15:00", "15:30", "16:00", "16:30", "17:00", "17:30");
    }

    @Test
    void shouldOfferNothingForPastDatesOrBeyondTheBookingWindow() {
        BusinessHoursService service = service(WEDNESDAY_NOON);

        assertThat(service.candidateStarts(LocalDate.of(2026, 12, 1), 30)).isEmpty();
        assertThat(service.candidateStarts(LocalDate.of(2027, 1, 1), 30)).isEmpty();
        assertThat(service.candidateStarts(LocalDate.of(2026, 12, 31), 30)).isNotEmpty();
    }

    @Test
    void shouldAcceptOnlyAlignedStartsInsideBusinessHours() {
        BusinessHoursService service = service(WEDNESDAY_NOON);

        assertThat(service.isBookable(at(THURSDAY, "15:00"), 60)).isTrue();
        assertThat(service.isBookable(at(THURSDAY, "15:15"), 30)).isFalse();
        assertThat(service.isBookable(at(THURSDAY, "12:00"), 30)).isFalse();
        assertThat(service.isBookable(at(THURSDAY, "11:30"), 60)).isFalse();
        assertThat(service.isBookable(at(THURSDAY, "17:30"), 60)).isFalse();
        assertThat(service.isBookable(at(THURSDAY, "07:30"), 30)).isFalse();
        assertThat(service.isBookable(at(SATURDAY, "10:00"), 30)).isFalse();
    }

    private static List<String> times(List<ZonedDateTime> starts) {
        return starts.stream().map(start -> start.format(DateTimeFormatter.ofPattern("HH:mm"))).toList();
    }
}
