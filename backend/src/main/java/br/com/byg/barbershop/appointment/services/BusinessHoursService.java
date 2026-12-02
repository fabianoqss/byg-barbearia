package br.com.byg.barbershop.appointment.services;

import br.com.byg.barbershop.appointment.config.BusinessHoursProperties;
import br.com.byg.barbershop.appointment.config.BusinessHoursProperties.TimeRange;
import br.com.byg.barbershop.appointment.dto.response.BusinessHoursResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BusinessHoursService {

    private final BusinessHoursProperties properties;
    private final Clock clock;

    public BusinessHoursResponseDTO describe() {
        return new BusinessHoursResponseDTO(properties);
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(properties.zoneId()));
    }

    public Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(properties.zoneId()).toInstant();
    }

    public List<ZonedDateTime> candidateStarts(LocalDate date, int durationMinutes) {
        TimeRange openingHours = properties.openingHours().get(date.getDayOfWeek());
        if (openingHours == null || !isWithinBookingWindow(date)) {
            return List.of();
        }
        Instant now = Instant.now(clock);
        Duration duration = Duration.ofMinutes(durationMinutes);
        LocalDateTime closing = date.atTime(openingHours.endsAt());
        List<ZonedDateTime> starts = new ArrayList<>();
        for (LocalDateTime start = date.atTime(openingHours.startsAt());
             !start.plus(duration).isAfter(closing);
             start = start.plusMinutes(properties.slotMinutes())) {
            ZonedDateTime startAt = start.atZone(properties.zoneId());
            if (startAt.toInstant().isAfter(now) && !overlapsBreak(start, start.plus(duration))) {
                starts.add(startAt);
            }
        }
        return starts;
    }

    public boolean isBookable(Instant startAt, int durationMinutes) {
        LocalDate date = LocalDate.ofInstant(startAt, properties.zoneId());
        return candidateStarts(date, durationMinutes).stream()
                .anyMatch(candidate -> candidate.toInstant().equals(startAt));
    }

    private boolean isWithinBookingWindow(LocalDate date) {
        LocalDate today = today();
        return !date.isBefore(today) && date.isBefore(today.plusDays(properties.bookingWindowDays()));
    }

    private boolean overlapsBreak(LocalDateTime start, LocalDateTime end) {
        return properties.breaks().stream()
                .anyMatch(range -> range.overlaps(start.toLocalTime(), end.toLocalTime()));
    }
}
