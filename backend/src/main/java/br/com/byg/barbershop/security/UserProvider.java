package br.com.byg.barbershop.security;

import br.com.byg.barbershop.security.principal.AuthenticatedUser;

import java.util.Optional;

public interface UserProvider {
    Optional<AuthenticatedUser> findByLogin(String login);
}
