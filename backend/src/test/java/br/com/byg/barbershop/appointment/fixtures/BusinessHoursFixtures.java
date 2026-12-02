package br.com.byg.barbershop.appointment.fixtures;

import br.com.byg.barbershop.appointment.config.BusinessHoursProperties;
import br.com.byg.barbershop.appointment.config.BusinessHoursProperties.TimeRange;
import br.com.byg.barbershop.appointment.services.BusinessHoursService;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class BusinessHoursFixtures {

    public static final ZoneId RECIFE = ZoneId.of("America/Recife");
    public static final LocalDate THURSDAY = LocalDate.of(2026, 12, 3);
    public static final LocalDate SATURDAY = LocalDate.of(2026, 12, 5);
    public static final Instant WEDNESDAY_NOON = Instant.parse("2026-12-02T15:00:00Z");

    private BusinessHoursFixtures() {
    }

    public static BusinessHoursService service(Instant now) {
        return new BusinessHoursService(properties(), Clock.fixed(now, RECIFE));
    }

    public static BusinessHoursProperties properties() {
        TimeRange weekday = new TimeRange(LocalTime.of(8, 0), LocalTime.of(18, 0));
        Map<DayOfWeek, TimeRange> openingHours = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY).stream()
                .collect(Collectors.toMap(Function.identity(), day -> weekday));
        return new BusinessHoursProperties(RECIFE, 30, 30, openingHours,
                List.of(new TimeRange(LocalTime.of(12, 0), LocalTime.of(13, 0))));
    }

    public static Instant at(LocalDate date, String time) {
        return date.atTime(LocalTime.parse(time)).atZone(RECIFE).toInstant();
    }
}
