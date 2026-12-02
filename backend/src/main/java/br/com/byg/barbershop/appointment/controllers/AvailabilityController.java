package br.com.byg.barbershop.appointment.controllers;

import br.com.byg.barbershop.appointment.dto.response.AvailabilityResponseDTO;
import br.com.byg.barbershop.appointment.services.AvailabilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RequiredArgsConstructor
@RestController
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @GetMapping("/api/barbers/{barberId}/availability")
    public AvailabilityResponseDTO findAvailability(@PathVariable Long barberId,
                                                    @RequestParam LocalDate date,
                                                    @RequestParam Long offeringId) {
        return availabilityService.findAvailability(barberId, date, offeringId);
    }
}
