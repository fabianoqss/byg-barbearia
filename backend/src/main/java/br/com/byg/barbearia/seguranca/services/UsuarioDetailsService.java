package br.com.byg.barbearia.seguranca.services;

import br.com.byg.barbearia.seguranca.ProvedorDeUsuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioDetailsService implements UserDetailsService {

    private final List<ProvedorDeUsuario> provedores;

    @Override
    public UserDetails loadUserByUsername(String login){
        return provedores.stream()
                .flatMap(provedor -> provedor.buscarPorLogin(login).stream())
                .findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
    }
}
