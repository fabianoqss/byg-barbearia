package br.com.byg.barbershop.barber.seed;

import br.com.byg.barbershop.barber.config.InitialBarberProperties;
import br.com.byg.barbershop.barber.dto.request.BarberRequestDTO;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import br.com.byg.barbershop.barber.services.BarberService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InitialBarberSeederTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @Mock
    private BarberRepository barberRepository;

    @Mock
    private BarberService barberService;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void createsTheInitialBarberWhenNoBarberExists() {
        when(barberRepository.count()).thenReturn(0L);

        seeder(validProperties()).run(new DefaultApplicationArguments());

        ArgumentCaptor<BarberRequestDTO> captor = ArgumentCaptor.forClass(BarberRequestDTO.class);
        verify(barberService).registerBarber(captor.capture());
        assertThat(captor.getValue()).isEqualTo(new BarberRequestDTO(
                "Barbeiro BYG", "11987654321", "barbeiro@byg.com.br", "52998224725",
                "senha-segura-123", LocalDate.of(1990, 5, 20)));
    }

    @Test
    void doesNothingWhenABarberAlreadyExists() {
        when(barberRepository.count()).thenReturn(1L);

        seeder(validProperties()).run(new DefaultApplicationArguments());

        verify(barberService, never()).registerBarber(any());
    }

    @Test
    void skipsWhenNoBarberExistsAndPropertiesAreNotConfigured() {
        when(barberRepository.count()).thenReturn(0L);

        seeder(new InitialBarberProperties(null, null, null, null, null, null))
                .run(new DefaultApplicationArguments());

        verify(barberService, never()).registerBarber(any());
    }

    @Test
    void failsWithoutExposingThePasswordWhenPropertiesAreInvalid() {
        when(barberRepository.count()).thenReturn(0L);
        InitialBarberProperties invalid = new InitialBarberProperties(
                "Barbeiro BYG", "email-invalido", "11987654321", "12345678900",
                LocalDate.of(1990, 5, 20), "curta");

        assertThatThrownBy(() -> seeder(invalid).run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("email")
                .hasMessageContaining("cpf")
                .hasMessageContaining("password")
                .hasMessageNotContaining("curta");
        verify(barberService, never()).registerBarber(any());
    }

    @Test
    void doesNotExposeThePasswordInToString() {
        assertThat(validProperties().toString()).doesNotContain("senha-segura-123");
    }

    private InitialBarberSeeder seeder(InitialBarberProperties properties) {
        return new InitialBarberSeeder(properties, barberRepository, barberService, validator);
    }

    private InitialBarberProperties validProperties() {
        return new InitialBarberProperties(
                "Barbeiro BYG", "barbeiro@byg.com.br", "11987654321", "52998224725",
                LocalDate.of(1990, 5, 20), "senha-segura-123");
    }
}
