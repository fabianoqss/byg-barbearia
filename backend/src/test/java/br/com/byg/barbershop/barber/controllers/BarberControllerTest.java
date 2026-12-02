package br.com.byg.barbershop.barber.controllers;

import br.com.byg.barbershop.barber.dto.request.BarberRequestDTO;
import br.com.byg.barbershop.barber.dto.response.BarberResponseDTO;
import br.com.byg.barbershop.barber.dto.response.BarberSummaryResponseDTO;
import br.com.byg.barbershop.barber.services.BarberService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BarberController.class)
@WithMockUser(roles = "BARBER")
class BarberControllerTest {

    private static final String VALID_CPF = "52998224725";
    private static final String VALID_PASSWORD = "securePassword123";
    private static final LocalDate VALID_BIRTH_DATE = LocalDate.of(1990, 5, 20);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BarberService barberService;

    @Test
    void shouldReturnCreatedWithoutPasswordWhenBarberDetailsAreValid() throws Exception {
        var request = new BarberRequestDTO("Ana Souza", "11912345678", "ana@email.com", VALID_CPF,
                VALID_PASSWORD, VALID_BIRTH_DATE);
        given(barberService.registerBarber(request))
                .willReturn(new BarberResponseDTO(1L, request.name(), request.phone(), request.email(),
                        request.birthDate()));

        postBarber(barberJson(VALID_CPF, VALID_PASSWORD, VALID_BIRTH_DATE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/barbers/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value(request.email()))
                .andExpect(jsonPath("$.password").doesNotHaveJsonPath());
    }

    @Test
    void shouldListBarbersWithoutPersonalData() throws Exception {
        given(barberService.listBarbers()).willReturn(List.of(new BarberSummaryResponseDTO(1L, "Ana Souza")));

        mockMvc.perform(get("/api/barbers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Ana Souza"))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].phone").doesNotExist());
    }

    @Test
    void shouldReturnBadRequestWithoutFieldErrorsWhenRequestBodyIsEmpty() throws Exception {
        postBarber("")
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").doesNotExist());

        then(barberService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnBadRequestWithFieldErrorsWhenRequiredFieldsAreMissing() throws Exception {
        expectBadRequestWithFieldErrors("{}", "name", "phone", "email", "cpf", "password", "birthDate");
    }

    @Test
    void shouldReturnBadRequestWithCpfErrorWhenCheckDigitsAreInvalid() throws Exception {
        expectBadRequestWithFieldErrors(barberJson("12345678900", VALID_PASSWORD, VALID_BIRTH_DATE), "cpf");
    }

    @Test
    void shouldReturnBadRequestWithCpfErrorWhenCpfIsFormatted() throws Exception {
        expectBadRequestWithFieldErrors(barberJson("123.456.789-09", VALID_PASSWORD, VALID_BIRTH_DATE), "cpf");
    }

    @Test
    void shouldReturnBadRequestWithBirthDateErrorWhenBirthDateIsInTheFuture() throws Exception {
        expectBadRequestWithFieldErrors(barberJson(VALID_CPF, VALID_PASSWORD, LocalDate.now().plusYears(1)),
                "birthDate");
    }

    @Test
    void shouldReturnBadRequestWithPasswordErrorWhenPasswordIsTooShort() throws Exception {
        expectBadRequestWithFieldErrors(barberJson(VALID_CPF, "short12", VALID_BIRTH_DATE), "password");
    }

    private ResultActions postBarber(String body) throws Exception {
        return mockMvc.perform(post("/api/barbers")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private void expectBadRequestWithFieldErrors(String body, String... fields) throws Exception {
        postBarber(body)
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder(fields)));

        then(barberService).shouldHaveNoInteractions();
    }

    private static String barberJson(String cpf, String password, LocalDate birthDate) {
        return """
                {
                  "name": "Ana Souza",
                  "email": "ana@email.com",
                  "phone": "11912345678",
                  "cpf": "%s",
                  "password": "%s",
                  "birthDate": "%s"
                }
                """.formatted(cpf, password, birthDate);
    }
}
