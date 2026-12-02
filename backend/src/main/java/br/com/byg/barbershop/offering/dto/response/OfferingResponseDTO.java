package br.com.byg.barbershop.offering.dto.response;

import br.com.byg.barbershop.offering.entities.Offering;

import java.math.BigDecimal;

public record OfferingResponseDTO(
        Long id,
        String name,
        Integer durationMinutes,
        BigDecimal price
) {
    public OfferingResponseDTO(Offering offering) {
        this(
                offering.getId(),
                offering.getName(),
                offering.getDurationMinutes(),
                offering.getPrice()
        );
    }
}
