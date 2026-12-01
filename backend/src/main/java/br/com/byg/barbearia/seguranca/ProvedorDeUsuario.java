package br.com.byg.barbearia.seguranca;

import br.com.byg.barbearia.seguranca.principal.UsuarioAutenticado;

import java.util.Optional;

public interface ProvedorDeUsuario {
    Optional<UsuarioAutenticado> buscarPorLogin(String login);
}
