package br.com.byg.barbershop.barber.provider;

import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.security.UserProvider;
import br.com.byg.barbershop.security.enums.Role;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BarberUserProvider implements UserProvider {

    private final BarberRepository barberRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<AuthenticatedUser> findByLogin(String login) {
        if (login == null || login.isBlank()) {
            return Optional.empty();
        }

        String normalizedLogin = login.strip();
        Optional<Barber> barber = normalizedLogin.contains("@")
                ? barberRepository.findByEmailIgnoreCase(normalizedLogin)
                : barberRepository.findByPhone(normalizedLogin.replaceAll("\\D+", ""));

        return barber.map(found -> new AuthenticatedUser(
                found.getId(), found.getName(), found.getEmail(), Role.BARBER, found.getPassword()));
    }
}
