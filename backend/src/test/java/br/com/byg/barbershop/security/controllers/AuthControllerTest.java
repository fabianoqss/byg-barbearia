package br.com.byg.barbershop.security.controllers;

import br.com.byg.barbershop.security.config.SecurityConfig;
import br.com.byg.barbershop.security.enums.Role;
import br.com.byg.barbershop.security.handlers.LoginFailureHandler;
import br.com.byg.barbershop.security.handlers.LoginSuccessHandler;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, LoginSuccessHandler.class, LoginFailureHandler.class})
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
@TestPropertySource(properties = "byg.security.remember-me.key=test-key")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void shouldReturnUnauthorizedWhenAnonymous() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnAuthenticatedBarber() throws Exception {
        AuthenticatedUser barber = new AuthenticatedUser(
                1L, "Barbeiro BYG", "barbeiro@byg.com.br", Role.BARBER, "{bcrypt}hash");

        mockMvc.perform(get("/api/auth/me").with(user(barber)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Barbeiro BYG"))
                .andExpect(jsonPath("$.email").value("barbeiro@byg.com.br"))
                .andExpect(jsonPath("$.role").value("BARBER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shouldReturnAuthenticatedCustomer() throws Exception {
        AuthenticatedUser customer = new AuthenticatedUser(
                7L, "João Silva", "joao@email.com", Role.CUSTOMER, "{bcrypt}hash");

        mockMvc.perform(get("/api/auth/me").with(user(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }
}
