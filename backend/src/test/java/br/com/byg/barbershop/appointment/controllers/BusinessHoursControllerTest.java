package br.com.byg.barbershop.appointment.controllers;

import br.com.byg.barbershop.appointment.dto.response.BusinessHoursResponseDTO;
import br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures;
import br.com.byg.barbershop.appointment.services.BusinessHoursService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BusinessHoursController.class)
@WithMockUser
class BusinessHoursControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BusinessHoursService businessHoursService;

    @Test
    void shouldDescribeOpenDaysInOrderAndBreaks() throws Exception {
        given(businessHoursService.describe())
                .willReturn(new BusinessHoursResponseDTO(BusinessHoursFixtures.properties()));

        mockMvc.perform(get("/api/business-hours"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeZone").value("America/Recife"))
                .andExpect(jsonPath("$.slotMinutes").value(30))
                .andExpect(jsonPath("$.days.length()").value(5))
                .andExpect(jsonPath("$.days[0].dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$.days[0].opensAt").value("08:00"))
                .andExpect(jsonPath("$.days[0].closesAt").value("18:00"))
                .andExpect(jsonPath("$.breaks[0].startsAt").value("12:00"));
    }
}
