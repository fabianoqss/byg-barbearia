package br.com.byg.barbershop.security.services;

import br.com.byg.barbershop.security.UserProvider;
import br.com.byg.barbershop.security.enums.Role;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;

class AppUserDetailsServiceTest {

    private static final String LOGIN = "ana@email.com";

    @Test
    void shouldReturnFirstUserWhenFirstProviderFindsLogin() {
        var user = new AuthenticatedUser(1L, "Ana Souza", LOGIN, Role.CUSTOMER, "{bcrypt}hash");
        UserProvider first = login -> Optional.of(user).filter(found -> found.getUsername().equals(login));
        UserProvider second = login -> fail("The second provider should not be called");
        var service = new AppUserDetailsService(List.of(first, second));

        assertThat(service.loadUserByUsername(LOGIN)).isSameAs(user);
    }

    @Test
    void shouldReturnSecondUserWhenFirstProviderDoesNotFindLogin() {
        var user = new AuthenticatedUser(2L, "Ana Souza", LOGIN, Role.BARBER, "{bcrypt}hash");
        UserProvider first = login -> Optional.empty();
        UserProvider second = login -> Optional.of(user).filter(found -> found.getUsername().equals(login));
        var service = new AppUserDetailsService(List.of(first, second));

        assertThat(service.loadUserByUsername(LOGIN)).isSameAs(user);
    }

    @Test
    void shouldThrowUsernameNotFoundExceptionWhenNeitherProviderFindsLogin() {
        UserProvider first = login -> Optional.empty();
        UserProvider second = login -> Optional.empty();
        var service = new AppUserDetailsService(List.of(first, second));

        assertThatThrownBy(() -> service.loadUserByUsername(LOGIN))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
