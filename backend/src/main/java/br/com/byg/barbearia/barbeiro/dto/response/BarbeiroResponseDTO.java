package br.com.byg.barbearia.barbeiro.dto.response;

import br.com.byg.barbearia.barbeiro.entities.Barbeiro;

import java.time.LocalDate;

public record BarbeiroResponseDTO(
        Long id,
        String nome,
        String telefone,
        String email,
        LocalDate dataNascimento
) {
    public BarbeiroResponseDTO(Barbeiro barbeiro) {
        this(
                barbeiro.getId(),
                barbeiro.getNome(),
                barbeiro.getTelefone(),
                barbeiro.getEmail(),
                barbeiro.getDataNascimento()
        );
    }
}
