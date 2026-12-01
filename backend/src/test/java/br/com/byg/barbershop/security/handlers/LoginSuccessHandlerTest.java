package br.com.byg.barbershop.security.handlers;

import br.com.byg.barbershop.security.enums.Role;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginSuccessHandlerTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final LoginSuccessHandler handler = new LoginSuccessHandler(jsonMapper);

    @Test
    void shouldRespondWithUserDetailsAndRoleWithoutExposingPassword() throws IOException {
        var user = new AuthenticatedUser(7L, "Ana", "ana@exemplo.com", Role.BARBER, "{bcrypt}hash");
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                user, null, user.getAuthorities());
        var response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, authentication);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentType()).isEqualTo("application/json");
        assertThat(response.getRedirectedUrl()).isNull();
        assertThat(jsonMapper.readTree(response.getContentAsByteArray()))
                .isEqualTo(jsonMapper.readTree("""
                        {"id":7,"name":"Ana","email":"ana@exemplo.com","role":"BARBER"}
                        """));
    }

    @Test
    void shouldFailWhenPrincipalIsNotAnAuthenticatedUser() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "ana@exemplo.com", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        assertThatThrownBy(() -> handler.onAuthenticationSuccess(
                new MockHttpServletRequest(), new MockHttpServletResponse(), authentication))
                .isInstanceOf(IllegalStateException.class);
    }
}
