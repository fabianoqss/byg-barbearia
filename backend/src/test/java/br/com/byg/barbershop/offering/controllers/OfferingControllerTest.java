package br.com.byg.barbershop.offering.controllers;

import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.offering.dto.request.OfferingRequestDTO;
import br.com.byg.barbershop.offering.dto.response.OfferingResponseDTO;
import br.com.byg.barbershop.offering.services.OfferingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OfferingController.class)
@WithMockUser(roles = "BARBER")
class OfferingControllerTest {

    private static final BigDecimal PRICE = new BigDecimal("45.00");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OfferingService offeringService;

    @Test
    void shouldReturnActiveOfferingsWhenListing() throws Exception {
        given(offeringService.listActiveOfferings())
                .willReturn(List.of(new OfferingResponseDTO(1L, "Corte", 30, PRICE)));

        mockMvc.perform(get("/api/offerings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Corte"))
                .andExpect(jsonPath("$[0].durationMinutes").value(30))
                .andExpect(jsonPath("$[0].price").value(45.00));
    }

    @Test
    void shouldReturnCreatedWithLocationWhenOfferingIsValid() throws Exception {
        var request = new OfferingRequestDTO("Corte", 30, PRICE);
        given(offeringService.createOffering(request)).willReturn(new OfferingResponseDTO(1L, "Corte", 30, PRICE));

        postOffering(offeringJson("Corte", 30, "45.00"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/offerings/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void shouldReturnBadRequestWithFieldErrorsWhenRequiredFieldsAreMissing() throws Exception {
        expectBadRequestWithFieldErrors("{}", "name", "durationMinutes", "price");
    }

    @Test
    void shouldReturnBadRequestWhenDurationAndPriceAreOutOfRange() throws Exception {
        expectBadRequestWithFieldErrors(offeringJson("Corte", 481, "-1.00"), "durationMinutes", "price");
    }

    @Test
    void shouldReturnBadRequestWhenPriceHasMoreThanTwoDecimals() throws Exception {
        expectBadRequestWithFieldErrors(offeringJson("Corte", 30, "45.999"), "price");
    }

    @Test
    void shouldReturnConflictWhenNameAlreadyExists() throws Exception {
        given(offeringService.createOffering(new OfferingRequestDTO("Corte", 30, PRICE)))
                .willThrow(new ConflictException("Já existe um serviço com esse nome."));

        postOffering(offeringJson("Corte", 30, "45.00"))
                .andExpect(status().isConflict())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.detail").value("Já existe um serviço com esse nome."));
    }

    @Test
    void shouldReturnUpdatedOfferingWhenUpdating() throws Exception {
        var request = new OfferingRequestDTO("Corte", 40, PRICE);
        given(offeringService.updateOffering(1L, request)).willReturn(new OfferingResponseDTO(1L, "Corte", 40, PRICE));

        mockMvc.perform(put("/api/offerings/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(offeringJson("Corte", 40, "45.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(40));
    }

    @Test
    void shouldReturnNoContentWhenDeactivating() throws Exception {
        mockMvc.perform(delete("/api/offerings/1").with(csrf()))
                .andExpect(status().isNoContent());

        then(offeringService).should().deactivateOffering(1L);
    }

    @Test
    void shouldReturnNotFoundWhenDeactivatingMissingOffering() throws Exception {
        willThrow(new ResourceNotFoundException("Serviço não encontrado.")).given(offeringService).deactivateOffering(99L);

        mockMvc.perform(delete("/api/offerings/99").with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Serviço não encontrado."));
    }

    private ResultActions postOffering(String body) throws Exception {
        return mockMvc.perform(post("/api/offerings")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private void expectBadRequestWithFieldErrors(String body, String... fields) throws Exception {
        postOffering(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder(fields)));

        then(offeringService).shouldHaveNoInteractions();
    }

    private static String offeringJson(String name, int durationMinutes, String price) {
        return """
                {
                  "name": "%s",
                  "durationMinutes": %d,
                  "price": %s
                }
                """.formatted(name, durationMinutes, price);
    }
}
