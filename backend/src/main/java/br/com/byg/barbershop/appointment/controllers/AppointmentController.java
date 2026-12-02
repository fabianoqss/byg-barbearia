package br.com.byg.barbershop.appointment.controllers;

import br.com.byg.barbershop.appointment.dto.request.AppointmentRequestDTO;
import br.com.byg.barbershop.appointment.dto.response.AppointmentResponseDTO;
import br.com.byg.barbershop.appointment.dto.response.BarberAppointmentResponseDTO;
import br.com.byg.barbershop.appointment.services.AppointmentService;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @PostMapping
    public ResponseEntity<AppointmentResponseDTO> createAppointment(
            @AuthenticationPrincipal(errorOnInvalidType = true) AuthenticatedUser customer,
            @Valid @RequestBody AppointmentRequestDTO appointmentRequestDTO) {
        AppointmentResponseDTO appointmentResponseDTO =
                appointmentService.createAppointment(customer.getId(), appointmentRequestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(appointmentResponseDTO.id())
                .toUri();
        return ResponseEntity.created(location).body(appointmentResponseDTO);
    }

    @GetMapping("/me")
    public List<AppointmentResponseDTO> listMyAppointments(
            @AuthenticationPrincipal(errorOnInvalidType = true) AuthenticatedUser customer) {
        return appointmentService.listCustomerAppointments(customer.getId());
    }

    @GetMapping("/barber")
    public List<BarberAppointmentResponseDTO> listBarberAppointments(
            @AuthenticationPrincipal(errorOnInvalidType = true) AuthenticatedUser barber,
            @RequestParam LocalDate date) {
        return appointmentService.listBarberAppointments(barber.getId(), date);
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelAppointment(
            @AuthenticationPrincipal(errorOnInvalidType = true) AuthenticatedUser user,
            @PathVariable Long id) {
        appointmentService.cancelAppointment(user.getId(), user.getRole(), id);
        return ResponseEntity.noContent().build();
    }
}
