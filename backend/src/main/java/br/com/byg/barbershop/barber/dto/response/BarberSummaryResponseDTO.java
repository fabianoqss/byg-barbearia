package br.com.byg.barbershop.barber.dto.response;

import br.com.byg.barbershop.barber.entities.Barber;

public record BarberSummaryResponseDTO(Long id, String name) {

    public BarberSummaryResponseDTO(Barber barber) {
        this(barber.getId(), barber.getName());
    }
}
