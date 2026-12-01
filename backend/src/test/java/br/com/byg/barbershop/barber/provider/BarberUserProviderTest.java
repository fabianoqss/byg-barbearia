package br.com.byg.barbershop.barber.provider;

import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.security.enums.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class BarberUserProviderTest {

    @Mock
    private BarberRepository barberRepository;

    @Test
    void shouldMapAuthenticatedBarberWhenLoginIsAnEmailWithSpacesAndUppercase() {
        var provider = new BarberUserProvider(barberRepository);
        var barber = new Barber(2L, "Ana Souza", "ana@email.com", "11987654321", "52998224725",
                LocalDate.of(1990, 5, 20), "{bcrypt}barberHash");
        given(barberRepository.findByEmailIgnoreCase("ANA@EMAIL.COM")).willReturn(Optional.of(barber));

        var result = provider.findByLogin("  ANA@EMAIL.COM  ");

        assertThat(result).hasValueSatisfying(user -> {
            assertThat(user.getId()).isEqualTo(2L);
            assertThat(user.getName()).isEqualTo("Ana Souza");
            assertThat(user.getEmail()).isEqualTo("ana@email.com");
            assertThat(user.getRole()).isEqualTo(Role.BARBER);
            assertThat(user.getPassword()).isEqualTo("{bcrypt}barberHash");
        });
        then(barberRepository).should().findByEmailIgnoreCase("ANA@EMAIL.COM");
        then(barberRepository).shouldHaveNoMoreInteractions();
    }

    @Test
    void shouldFindBarberByDigitsWhenLoginIsAFormattedPhone() {
        var provider = new BarberUserProvider(barberRepository);
        var barber = new Barber(2L, "Ana Souza", "ana@email.com", "11987654321", "52998224725",
                LocalDate.of(1990, 5, 20), "{bcrypt}barberHash");
        given(barberRepository.findByPhone("11987654321")).willReturn(Optional.of(barber));

        var result = provider.findByLogin("(11) 98765-4321");

        assertThat(result).isPresent();
        then(barberRepository).should().findByPhone("11987654321");
        then(barberRepository).shouldHaveNoMoreInteractions();
    }

    @Test
    void shouldReturnEmptyWhenBarberIsNotFound() {
        var provider = new BarberUserProvider(barberRepository);
        given(barberRepository.findByEmailIgnoreCase("missing@email.com")).willReturn(Optional.empty());

        assertThat(provider.findByLogin("missing@email.com")).isEmpty();

        then(barberRepository).should().findByEmailIgnoreCase("missing@email.com");
        then(barberRepository).shouldHaveNoMoreInteractions();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " \t\n ")
    void shouldSkipRepositoryWhenLoginIsNullOrBlank(String login) {
        var provider = new BarberUserProvider(barberRepository);

        assertThat(provider.findByLogin(login)).isEmpty();

        then(barberRepository).shouldHaveNoInteractions();
    }
}
