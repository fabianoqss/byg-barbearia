package br.com.byg.barbershop.customer.dto.response;

import br.com.byg.barbershop.customer.entities.Customer;

public record CustomerResponseDTO(
        Long id,
        String name,
        String email,
        String phone
) {
    public CustomerResponseDTO(Customer customer) {
        this(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone()
        );
    }
}
