package br.com.byg.barbershop.security.services;

import br.com.byg.barbershop.security.UserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AppUserDetailsService implements UserDetailsService {

    private final List<UserProvider> providers;

    @Override
    public UserDetails loadUserByUsername(String login){
        return providers.stream()
                .flatMap(provider -> provider.findByLogin(login).stream())
                .findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
    }
}
