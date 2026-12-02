package br.com.byg.barbershop.appointment.controllers;

import br.com.byg.barbershop.appointment.dto.response.BusinessHoursResponseDTO;
import br.com.byg.barbershop.appointment.services.BusinessHoursService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
public class BusinessHoursController {

    private final BusinessHoursService businessHoursService;

    @GetMapping("/api/business-hours")
    public BusinessHoursResponseDTO describe() {
        return businessHoursService.describe();
    }
}
