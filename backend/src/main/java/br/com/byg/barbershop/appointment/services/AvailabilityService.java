package br.com.byg.barbershop.appointment.services;

import br.com.byg.barbershop.appointment.dto.response.AvailabilityResponseDTO;
import br.com.byg.barbershop.appointment.dto.response.AvailabilityResponseDTO.Slot;
import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.appointment.repositories.AppointmentRepository;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.offering.repositories.OfferingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final BusinessHoursService businessHoursService;
    private final AppointmentRepository appointmentRepository;
    private final BarberRepository barberRepository;
    private final OfferingRepository offeringRepository;

    @Transactional(readOnly = true)
    public AvailabilityResponseDTO findAvailability(Long barberId, LocalDate date, Long offeringId) {
        if (!barberRepository.existsById(barberId)) {
            throw new ResourceNotFoundException("Barbeiro não encontrado.");
        }
        Offering offering = offeringRepository.findById(offeringId)
                .filter(Offering::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado."));

        List<ZonedDateTime> candidates = businessHoursService.candidateStarts(date, offering.getDurationMinutes());
        if (candidates.isEmpty()) {
            return new AvailabilityResponseDTO(date, barberId, offeringId, List.of());
        }

        Instant dayStart = businessHoursService.startOfDay(date);
        List<Appointment> booked = appointmentRepository.findScheduledByBarberOverlapping(
                barberId, dayStart, businessHoursService.startOfDay(date.plusDays(1)));
        Duration duration = Duration.ofMinutes(offering.getDurationMinutes());

        List<Slot> slots = candidates.stream()
                .filter(start -> isFree(start.toInstant(), start.toInstant().plus(duration), booked))
                .map(start -> new Slot(start.toOffsetDateTime(), start.format(TIME_FORMAT)))
                .toList();
        return new AvailabilityResponseDTO(date, barberId, offeringId, slots);
    }

    private static boolean isFree(Instant start, Instant end, List<Appointment> booked) {
        return booked.stream().noneMatch(appointment ->
                start.isBefore(appointment.getEndAt()) && end.isAfter(appointment.getStartAt()));
    }
}
