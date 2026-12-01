package br.com.byg.barbearia.seguranca.dto.response;

import br.com.byg.barbearia.seguranca.enums.Papel;
import br.com.byg.barbearia.seguranca.principal.UsuarioAutenticado;

public record UsuarioAutenticadoResponseDTO(
        Long id,
        String nome,
        String email,
        Papel papel
) {
    public UsuarioAutenticadoResponseDTO(UsuarioAutenticado usuario) {
        this(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPapel());
    }
}
