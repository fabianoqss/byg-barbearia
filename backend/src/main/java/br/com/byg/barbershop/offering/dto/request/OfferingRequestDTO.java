package br.com.byg.barbershop.offering.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record OfferingRequestDTO(
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 60, message = "O nome deve ter no máximo 60 caracteres.")
        String name,

        @NotNull(message = "A duração é obrigatória.")
        @Min(value = 5, message = "A duração deve ser de no mínimo 5 minutos.")
        @Max(value = 480, message = "A duração deve ser de no máximo 480 minutos.")
        Integer durationMinutes,

        @NotNull(message = "O preço é obrigatório.")
        @DecimalMin(value = "0.00", message = "O preço não pode ser negativo.")
        @Digits(integer = 6, fraction = 2, message = "O preço deve ter no máximo 6 dígitos inteiros e 2 decimais.")
        BigDecimal price
) {
}
