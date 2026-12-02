package br.com.byg.barbershop.notification.controllers;

import br.com.byg.barbershop.common.exceptions.BusinessRuleException;
import br.com.byg.barbershop.notification.services.ChannelLinkService;
import br.com.byg.barbershop.security.config.SecurityConfig;
import br.com.byg.barbershop.security.enums.Role;
import br.com.byg.barbershop.security.handlers.LoginFailureHandler;
import br.com.byg.barbershop.security.handlers.LoginSuccessHandler;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationChannelController.class)
@Import({SecurityConfig.class, LoginSuccessHandler.class, LoginFailureHandler.class})
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
@TestPropertySource(properties = "byg.security.remember-me.key=test-key")
class NotificationChannelControllerTest {

    private static final String VALID_TOKEN = "A".repeat(43);
    private static final AuthenticatedUser CUSTOMER =
            new AuthenticatedUser(7L, "João Silva", "joao@example.com", Role.CUSTOMER, null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChannelLinkService linkService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void shouldLinkTheAuthenticatedUserAndReturnNoContentForAValidToken() throws Exception {
        mockMvc.perform(linkTelegram(VALID_TOKEN).with(user(CUSTOMER)).with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        then(linkService).should().link(Role.CUSTOMER, 7L, "João Silva", VALID_TOKEN);
    }

    @ParameterizedTest
    @ValueSource(strings = {"short", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA+"})
    void shouldReturnBadRequestWhenTheTokenIsMalformed(String token) throws Exception {
        mockMvc.perform(linkTelegram(token).with(user(CUSTOMER)).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("token"));

        then(linkService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnUnauthorizedForAnAnonymousRequestWithCsrf() throws Exception {
        mockMvc.perform(linkTelegram(VALID_TOKEN).with(csrf()))
                .andExpect(status().isUnauthorized());

        then(linkService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnForbiddenWhenTheAuthenticatedRequestHasNoCsrfToken() throws Exception {
        mockMvc.perform(linkTelegram(VALID_TOKEN).with(user(CUSTOMER)))
                .andExpect(status().isForbidden());

        then(linkService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnUnprocessableContentWhenTheServiceRejectsTheToken() throws Exception {
        String error = "Link do Telegram inválido ou expirado.";
        willThrow(new BusinessRuleException(error)).given(linkService)
                .link(Role.CUSTOMER, 7L, "João Silva", VALID_TOKEN);

        mockMvc.perform(linkTelegram(VALID_TOKEN).with(user(CUSTOMER)).with(csrf()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(error));

        then(linkService).should().link(Role.CUSTOMER, 7L, "João Silva", VALID_TOKEN);
    }

    private static MockHttpServletRequestBuilder linkTelegram(String token) {
        return post("/api/notification-channels/telegram")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"token": "%s"}
                        """.formatted(token));
    }
}
