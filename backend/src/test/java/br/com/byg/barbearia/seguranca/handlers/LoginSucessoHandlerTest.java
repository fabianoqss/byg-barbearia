package br.com.byg.barbearia.seguranca.handlers;

import br.com.byg.barbearia.seguranca.enums.Papel;
import br.com.byg.barbearia.seguranca.principal.UsuarioAutenticado;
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

class LoginSucessoHandlerTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final LoginSucessoHandler handler = new LoginSucessoHandler(jsonMapper);

    @Test
    void deveResponderComDadosDoUsuarioEPapelSemExporSenha() throws IOException {
        var usuario = new UsuarioAutenticado(7L, "Ana", "ana@exemplo.com", Papel.BARBEIRO, "{bcrypt}hash");
        var autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                usuario, null, usuario.getAuthorities());
        var resposta = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), resposta, autenticacao);

        assertThat(resposta.getStatus()).isEqualTo(200);
        assertThat(resposta.getContentType()).isEqualTo("application/json");
        assertThat(resposta.getRedirectedUrl()).isNull();
        assertThat(jsonMapper.readTree(resposta.getContentAsByteArray()))
                .isEqualTo(jsonMapper.readTree("""
                        {"id":7,"nome":"Ana","email":"ana@exemplo.com","papel":"BARBEIRO"}
                        """));
    }

    @Test
    void deveFalharQuandoPrincipalNaoForUsuarioAutenticado() {
        var autenticacao = UsernamePasswordAuthenticationToken.authenticated(
                "ana@exemplo.com", null, List.of(new SimpleGrantedAuthority("ROLE_CLIENTE")));

        assertThatThrownBy(() -> handler.onAuthenticationSuccess(
                new MockHttpServletRequest(), new MockHttpServletResponse(), autenticacao))
                .isInstanceOf(IllegalStateException.class);
    }
}
