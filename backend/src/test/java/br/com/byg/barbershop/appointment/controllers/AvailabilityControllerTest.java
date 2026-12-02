package br.com.byg.barbershop.appointment.controllers;

import br.com.byg.barbershop.appointment.dto.response.AvailabilityResponseDTO;
import br.com.byg.barbershop.appointment.dto.response.AvailabilityResponseDTO.Slot;
import br.com.byg.barbershop.appointment.services.AvailabilityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AvailabilityController.class)
@WithMockUser
class AvailabilityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AvailabilityService availabilityService;

    @Test
    void shouldReturnSlotsWithShopOffset() throws Exception {
        LocalDate date = LocalDate.of(2026, 12, 3);
        given(availabilityService.findAvailability(1L, date, 3L)).willReturn(new AvailabilityResponseDTO(date, 1L, 3L,
                List.of(new Slot(OffsetDateTime.parse("2026-12-03T16:00:00-03:00"), "16:00"))));

        mockMvc.perform(get("/api/barbers/1/availability").param("date", "2026-12-03").param("offeringId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-12-03"))
                .andExpect(jsonPath("$.slots[0].startAt").value("2026-12-03T16:00:00-03:00"))
                .andExpect(jsonPath("$.slots[0].time").value("16:00"));
    }

    @Test
    void shouldReturnBadRequestWhenDateIsMissing() throws Exception {
        mockMvc.perform(get("/api/barbers/1/availability").param("offeringId", "3"))
                .andExpect(status().isBadRequest());

        then(availabilityService).shouldHaveNoInteractions();
    }
}
