package br.com.byg.barbershop.barber.controllers;

import br.com.byg.barbershop.barber.dto.request.BarberRequestDTO;
import br.com.byg.barbershop.barber.dto.response.BarberResponseDTO;
import br.com.byg.barbershop.barber.dto.response.BarberSummaryResponseDTO;
import br.com.byg.barbershop.barber.services.BarberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/barbers")
public class BarberController {

    private final BarberService barberService;

    @GetMapping
    public List<BarberSummaryResponseDTO> listBarbers() {
        return barberService.listBarbers();
    }

    @PostMapping
    public ResponseEntity<BarberResponseDTO> registerBarber(@Valid @RequestBody BarberRequestDTO barberRequestDTO) {
        BarberResponseDTO barberResponseDTO = barberService.registerBarber(barberRequestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(barberResponseDTO.id())
                .toUri();
        return ResponseEntity.created(location).body(barberResponseDTO);
    }

}
