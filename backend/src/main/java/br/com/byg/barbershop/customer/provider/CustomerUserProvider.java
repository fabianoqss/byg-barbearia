package br.com.byg.barbershop.customer.provider;

import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.customer.repositories.CustomerRepository;
import br.com.byg.barbershop.security.UserProvider;
import br.com.byg.barbershop.security.enums.Role;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CustomerUserProvider implements UserProvider {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<AuthenticatedUser> findByLogin(String login) {
        if (login == null || login.isBlank()) {
            return Optional.empty();
        }

        String normalizedLogin = login.strip();
        Optional<Customer> customer = normalizedLogin.contains("@")
                ? customerRepository.findByEmailIgnoreCase(normalizedLogin)
                : customerRepository.findByPhone(normalizedLogin.replaceAll("\\D+", ""));

        return customer.map(found -> new AuthenticatedUser(
                found.getId(), found.getName(), found.getEmail(), Role.CUSTOMER, found.getPassword()));
    }
}
