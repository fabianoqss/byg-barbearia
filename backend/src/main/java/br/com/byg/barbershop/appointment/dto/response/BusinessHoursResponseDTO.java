package br.com.byg.barbershop.appointment.dto.response;

import br.com.byg.barbershop.appointment.config.BusinessHoursProperties;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public record BusinessHoursResponseDTO(
        String timeZone,
        int slotMinutes,
        int bookingWindowDays,
        List<OpeningDay> days,
        List<Break> breaks
) {

    public BusinessHoursResponseDTO(BusinessHoursProperties properties) {
        this(
                properties.zoneId().getId(),
                properties.slotMinutes(),
                properties.bookingWindowDays(),
                properties.openingHours().entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .map(entry -> new OpeningDay(entry.getKey(), entry.getValue().startsAt(),
                                entry.getValue().endsAt()))
                        .toList(),
                properties.breaks().stream()
                        .sorted(Comparator.comparing(BusinessHoursProperties.TimeRange::startsAt))
                        .map(range -> new Break(range.startsAt(), range.endsAt()))
                        .toList()
        );
    }

    public record OpeningDay(
            DayOfWeek dayOfWeek,
            @JsonFormat(pattern = "HH:mm") LocalTime opensAt,
            @JsonFormat(pattern = "HH:mm") LocalTime closesAt
    ) {
    }

    public record Break(
            @JsonFormat(pattern = "HH:mm") LocalTime startsAt,
            @JsonFormat(pattern = "HH:mm") LocalTime endsAt
    ) {
    }
}
