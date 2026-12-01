package br.com.byg.barbearia.barbeiro.controllers;

import br.com.byg.barbearia.barbeiro.dto.request.BarbeiroRequestDTO;
import br.com.byg.barbearia.barbeiro.dto.response.BarbeiroResponseDTO;
import br.com.byg.barbearia.barbeiro.services.BarbeiroService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RequiredArgsConstructor
@RestController
@RequestMapping("/barbeiros")
public class BarbeiroController {

    private final BarbeiroService barbeiroService;

    @PutMapping
    public ResponseEntity<BarbeiroResponseDTO> cadastrarBarbeiro(@RequestBody BarbeiroRequestDTO barbeiroRequestDTO) {
        BarbeiroResponseDTO barbeiroResponseDTO = barbeiroService.cadastrarBarbeiro(barbeiroRequestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(barbeiroResponseDTO.id())
                .toUri();
        return ResponseEntity.created(location).body(barbeiroResponseDTO);
    }

}
