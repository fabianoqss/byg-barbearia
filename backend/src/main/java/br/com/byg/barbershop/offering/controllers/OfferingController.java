package br.com.byg.barbershop.offering.controllers;

import br.com.byg.barbershop.offering.dto.request.OfferingRequestDTO;
import br.com.byg.barbershop.offering.dto.response.OfferingResponseDTO;
import br.com.byg.barbershop.offering.services.OfferingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/offerings")
public class OfferingController {

    private final OfferingService offeringService;

    @GetMapping
    public List<OfferingResponseDTO> listActiveOfferings() {
        return offeringService.listActiveOfferings();
    }

    @PostMapping
    public ResponseEntity<OfferingResponseDTO> createOffering(@Valid @RequestBody OfferingRequestDTO offeringRequestDTO) {
        OfferingResponseDTO offeringResponseDTO = offeringService.createOffering(offeringRequestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(offeringResponseDTO.id())
                .toUri();
        return ResponseEntity.created(location).body(offeringResponseDTO);
    }

    @PutMapping("/{id}")
    public OfferingResponseDTO updateOffering(@PathVariable Long id,
                                              @Valid @RequestBody OfferingRequestDTO offeringRequestDTO) {
        return offeringService.updateOffering(id, offeringRequestDTO);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateOffering(@PathVariable Long id) {
        offeringService.deactivateOffering(id);
        return ResponseEntity.noContent().build();
    }
}
