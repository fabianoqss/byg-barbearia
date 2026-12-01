package br.com.byg.barbershop.barber.services;

import br.com.byg.barbershop.barber.dto.request.BarberRequestDTO;
import br.com.byg.barbershop.barber.dto.response.BarberResponseDTO;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.barber.repositories.BarberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class BarberServiceTest {

    @Mock
    private BarberRepository barberRepository;

    @Captor
    private ArgumentCaptor<Barber> barberCaptor;

    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void shouldStoreHashedPasswordAndOmitItFromResponseWhenRegisteringBarber() {
        var service = new BarberService(barberRepository, passwordEncoder);
        var request = new BarberRequestDTO("Ana Souza", "11912345678", "ana@email.com", "52998224725",
                "securePassword123", LocalDate.of(1990, 5, 20));
        given(barberRepository.save(any(Barber.class))).willAnswer(invocation -> {
            Barber barber = invocation.getArgument(0);
            barber.setId(1L);
            return barber;
        });

        BarberResponseDTO response = service.registerBarber(request);

        then(barberRepository).should().save(barberCaptor.capture());
        Barber saved = barberCaptor.getValue();
        assertThat(saved.getName()).isEqualTo(request.name());
        assertThat(saved.getEmail()).isEqualTo(request.email());
        assertThat(saved.getPhone()).isEqualTo(request.phone());
        assertThat(saved.getCpf()).isEqualTo(request.cpf());
        assertThat(saved.getBirthDate()).isEqualTo(request.birthDate());
        assertThat(saved.getPassword()).isNotEqualTo(request.password()).startsWith("{bcrypt}");
        assertThat(passwordEncoder.matches(request.password(), saved.getPassword())).isTrue();

        assertThat(response).isEqualTo(new BarberResponseDTO(1L, request.name(), request.phone(), request.email(),
                request.birthDate()));
        assertThat(jsonMapper.readTree(jsonMapper.writeValueAsString(response)).has("password")).isFalse();
    }
}
