package br.com.byg.barbershop.appointment.controllers;

import br.com.byg.barbershop.appointment.dto.request.AppointmentRequestDTO;
import br.com.byg.barbershop.appointment.dto.response.AppointmentResponseDTO;
import br.com.byg.barbershop.appointment.dto.response.BarberAppointmentResponseDTO;
import br.com.byg.barbershop.appointment.enums.AppointmentStatus;
import br.com.byg.barbershop.appointment.services.AppointmentService;
import br.com.byg.barbershop.common.exceptions.ConflictException;
import br.com.byg.barbershop.common.exceptions.ResourceNotFoundException;
import br.com.byg.barbershop.security.enums.Role;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AppointmentController.class)
class AppointmentControllerTest {

    private static final AuthenticatedUser CUSTOMER =
            new AuthenticatedUser(7L, "Ana", "ana@example.com", Role.CUSTOMER, "{bcrypt}hash");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AppointmentService appointmentService;

    @Test
    void shouldReturnCreatedForTheAuthenticatedCustomer() throws Exception {
        String startAt = OffsetDateTime.now().plusDays(1).withNano(0).toString();
        given(appointmentService.createAppointment(eq(7L), any(AppointmentRequestDTO.class)))
                .willReturn(new AppointmentResponseDTO(10L, 1L, "Rafael", "Corte", new BigDecimal("45.00"),
                        Instant.parse("2026-12-10T13:00:00Z"), Instant.parse("2026-12-10T13:30:00Z"),
                        AppointmentStatus.SCHEDULED));

        postAppointment(appointmentJson(1L, 2L, startAt))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/appointments/10"))
                .andExpect(jsonPath("$.barberName").value("Rafael"))
                .andExpect(jsonPath("$.startAt").value("2026-12-10T13:00:00Z"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        then(appointmentService).should().createAppointment(eq(7L), any(AppointmentRequestDTO.class));
    }

    @Test
    void shouldReturnBadRequestWhenRequiredFieldsAreMissing() throws Exception {
        postAppointment("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("barberId", "offeringId", "startAt")));

        then(appointmentService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnBadRequestWhenStartIsInThePast() throws Exception {
        postAppointment(appointmentJson(1L, 2L, OffsetDateTime.now().minusHours(1).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("startAt")));

        then(appointmentService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnConflictWhenSlotIsTaken() throws Exception {
        given(appointmentService.createAppointment(eq(7L), any(AppointmentRequestDTO.class)))
                .willThrow(new ConflictException("Esse horário não está mais disponível com esse barbeiro."));

        postAppointment(appointmentJson(1L, 2L, OffsetDateTime.now().plusDays(1).toString()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Esse horário não está mais disponível com esse barbeiro."));
    }

    @Test
    void shouldListAppointmentsOfTheAuthenticatedCustomer() throws Exception {
        given(appointmentService.listCustomerAppointments(7L))
                .willReturn(List.of(new AppointmentResponseDTO(10L, 1L, "Rafael", "Corte", new BigDecimal("45.00"),
                        Instant.parse("2026-12-10T13:00:00Z"), Instant.parse("2026-12-10T13:30:00Z"),
                        AppointmentStatus.SCHEDULED)));

        mockMvc.perform(get("/api/appointments/me").with(user(CUSTOMER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].offeringName").value("Corte"));
    }

    @Test
    void shouldReturnNoContentWhenCancelling() throws Exception {
        mockMvc.perform(patch("/api/appointments/10/cancel").with(user(CUSTOMER)).with(csrf()))
                .andExpect(status().isNoContent());

        then(appointmentService).should().cancelAppointment(7L, Role.CUSTOMER, 10L);
    }

    @Test
    void shouldReturnNotFoundWhenCancellingAppointmentOfAnotherCustomer() throws Exception {
        willThrow(new ResourceNotFoundException("Agendamento não encontrado."))
                .given(appointmentService).cancelAppointment(7L, Role.CUSTOMER, 10L);

        mockMvc.perform(patch("/api/appointments/10/cancel").with(user(CUSTOMER)).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldListTheAuthenticatedBarberAgendaForTheDay() throws Exception {
        AuthenticatedUser barber = new AuthenticatedUser(1L, "Rafael", "rafael@example.com", Role.BARBER, "{bcrypt}hash");
        given(appointmentService.listBarberAppointments(1L, LocalDate.of(2026, 12, 10)))
                .willReturn(List.of(new BarberAppointmentResponseDTO(10L, "Ana", "11910000001", "Corte",
                        new BigDecimal("45.00"), Instant.parse("2026-12-10T13:00:00Z"),
                        Instant.parse("2026-12-10T13:30:00Z"), AppointmentStatus.SCHEDULED)));

        mockMvc.perform(get("/api/appointments/barber").param("date", "2026-12-10").with(user(barber)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerName").value("Ana"))
                .andExpect(jsonPath("$[0].customerPhone").value("11910000001"));
    }

    private ResultActions postAppointment(String body) throws Exception {
        return mockMvc.perform(post("/api/appointments")
                .with(user(CUSTOMER))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static String appointmentJson(Long barberId, Long offeringId, String startAt) {
        return """
                {
                  "barberId": %d,
                  "offeringId": %d,
                  "startAt": "%s"
                }
                """.formatted(barberId, offeringId, startAt);
    }
}
