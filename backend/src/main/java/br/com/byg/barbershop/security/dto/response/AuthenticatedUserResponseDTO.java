package br.com.byg.barbershop.security.dto.response;

import br.com.byg.barbershop.security.enums.Role;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;

public record AuthenticatedUserResponseDTO(
        Long id,
        String name,
        String email,
        Role role
) {
    public AuthenticatedUserResponseDTO(AuthenticatedUser user) {
        this(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
