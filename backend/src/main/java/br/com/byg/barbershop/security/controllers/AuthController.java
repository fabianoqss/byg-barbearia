package br.com.byg.barbershop.security.controllers;

import br.com.byg.barbershop.security.dto.response.AuthenticatedUserResponseDTO;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @GetMapping("/me")
    public AuthenticatedUserResponseDTO me(@AuthenticationPrincipal(errorOnInvalidType = true) AuthenticatedUser user) {
        return new AuthenticatedUserResponseDTO(user);
    }
}
