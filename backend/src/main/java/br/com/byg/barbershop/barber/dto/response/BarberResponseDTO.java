package br.com.byg.barbershop.barber.dto.response;

import br.com.byg.barbershop.barber.entities.Barber;

import java.time.LocalDate;

public record BarberResponseDTO(
        Long id,
        String name,
        String phone,
        String email,
        LocalDate birthDate
) {
    public BarberResponseDTO(Barber barber) {
        this(
                barber.getId(),
                barber.getName(),
                barber.getPhone(),
                barber.getEmail(),
                barber.getBirthDate()
        );
    }
}
