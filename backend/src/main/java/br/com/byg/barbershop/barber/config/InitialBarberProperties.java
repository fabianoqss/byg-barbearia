package br.com.byg.barbershop.barber.config;

import br.com.byg.barbershop.barber.dto.request.BarberRequestDTO;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalDate;
import java.util.stream.Stream;

@ConfigurationProperties("byg.barber.initial")
public record InitialBarberProperties(
        String name,
        String email,
        String phone,
        String cpf,
        LocalDate birthDate,
        String password
) {

    public boolean isConfigured() {
        return birthDate != null || Stream.of(name, email, phone, cpf, password)
                .anyMatch(value -> value != null && !value.isBlank());
    }

    public BarberRequestDTO toRequest() {
        return new BarberRequestDTO(name, phone, email, cpf, password, birthDate);
    }

    @Override
    public String toString() {
        return "InitialBarberProperties[name=" + name + ", email=" + email + ", password=****]";
    }
}
