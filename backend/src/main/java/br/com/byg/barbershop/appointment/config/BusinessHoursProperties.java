package br.com.byg.barbershop.appointment.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Validated
@ConfigurationProperties("byg.scheduling")
public record BusinessHoursProperties(
        @NotNull ZoneId zoneId,
        @Min(5) @Max(120) int slotMinutes,
        @Min(1) @Max(365) int bookingWindowDays,
        @NotEmpty Map<DayOfWeek, @Valid TimeRange> openingHours,
        List<@Valid TimeRange> breaks
) {

    public BusinessHoursProperties {
        openingHours = Map.copyOf(openingHours);
        breaks = breaks == null ? List.of() : List.copyOf(breaks);
        openingHours.values().forEach(TimeRange::requireValid);
        breaks.forEach(TimeRange::requireValid);
    }

    public record TimeRange(@NotNull LocalTime startsAt, @NotNull LocalTime endsAt) {

        void requireValid() {
            if (!endsAt.isAfter(startsAt)) {
                throw new IllegalArgumentException("Invalid time range " + startsAt + "-" + endsAt);
            }
        }

        public boolean overlaps(LocalTime start, LocalTime end) {
            return start.isBefore(endsAt) && end.isAfter(startsAt);
        }
    }
}
