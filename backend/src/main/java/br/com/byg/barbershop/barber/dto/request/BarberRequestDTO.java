package br.com.byg.barbershop.barber.dto.request;

import java.time.LocalDate;

public record BarberRequestDTO(
        String name,
        String phone,
        String email,
        String cpf,
        String password,
        LocalDate birthDate
) {
}
