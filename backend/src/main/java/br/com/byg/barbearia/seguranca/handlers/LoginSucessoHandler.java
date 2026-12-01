package br.com.byg.barbearia.seguranca.handlers;

import br.com.byg.barbearia.seguranca.dto.response.UsuarioAutenticadoResponseDTO;
import br.com.byg.barbearia.seguranca.principal.UsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class LoginSucessoHandler implements AuthenticationSuccessHandler {

    private final JsonMapper jsonMapper;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        if (!(authentication.getPrincipal() instanceof UsuarioAutenticado usuario)) {
            throw new IllegalStateException("Principal autenticado de tipo inesperado.");
        }
        response.setStatus(HttpStatus.OK.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), new UsuarioAutenticadoResponseDTO(usuario));
    }
}
