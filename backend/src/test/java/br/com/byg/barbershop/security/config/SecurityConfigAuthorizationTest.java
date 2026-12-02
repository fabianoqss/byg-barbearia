package br.com.byg.barbershop.security.config;

import br.com.byg.barbershop.appointment.controllers.AppointmentController;
import br.com.byg.barbershop.appointment.controllers.AvailabilityController;
import br.com.byg.barbershop.appointment.controllers.BusinessHoursController;
import br.com.byg.barbershop.appointment.services.AvailabilityService;
import br.com.byg.barbershop.appointment.services.BusinessHoursService;
import br.com.byg.barbershop.appointment.services.AppointmentService;
import br.com.byg.barbershop.barber.controllers.BarberController;
import br.com.byg.barbershop.barber.dto.request.BarberRequestDTO;
import br.com.byg.barbershop.barber.dto.response.BarberResponseDTO;
import br.com.byg.barbershop.barber.services.BarberService;
import br.com.byg.barbershop.customer.controllers.CustomerController;
import br.com.byg.barbershop.customer.dto.request.CustomerRequestDTO;
import br.com.byg.barbershop.customer.dto.response.CustomerResponseDTO;
import br.com.byg.barbershop.customer.services.CustomerService;
import br.com.byg.barbershop.offering.controllers.OfferingController;
import br.com.byg.barbershop.offering.services.OfferingService;
import br.com.byg.barbershop.security.handlers.LoginFailureHandler;
import br.com.byg.barbershop.security.handlers.LoginSuccessHandler;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({CustomerController.class, BarberController.class, OfferingController.class,
        AppointmentController.class, AvailabilityController.class, BusinessHoursController.class})
@Import({SecurityConfig.class, LoginSuccessHandler.class, LoginFailureHandler.class})
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
@TestPropertySource(properties = "byg.security.remember-me.key=test-key")
class SecurityConfigAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private BarberService barberService;

    @MockitoBean
    private OfferingService offeringService;

    @MockitoBean
    private AppointmentService appointmentService;

    @MockitoBean
    private AvailabilityService availabilityService;

    @MockitoBean
    private BusinessHoursService businessHoursService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void shouldReturnUnauthorizedWhenAnonymousUserPostsBarber() throws Exception {
        mockMvc.perform(postBarber().with(csrf()))
                .andExpect(status().isUnauthorized());

        then(barberService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnForbiddenWhenCustomerPostsBarber() throws Exception {
        mockMvc.perform(postBarber().with(user("customer").roles("CUSTOMER")).with(csrf()))
                .andExpect(status().isForbidden());

        then(barberService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnCreatedWhenBarberPostsBarberWithCsrf() throws Exception {
        given(barberService.registerBarber(any(BarberRequestDTO.class)))
                .willReturn(new BarberResponseDTO(1L, "Ana Souza", "11912345678", "ana@email.com",
                        LocalDate.of(1990, 5, 20)));

        mockMvc.perform(postBarber().with(user("barber").roles("BARBER")).with(csrf()))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldReturnCreatedWhenAnonymousUserPostsCustomerWithCsrf() throws Exception {
        given(customerService.registerCustomer(any(CustomerRequestDTO.class)))
                .willReturn(new CustomerResponseDTO(1L, "João Silva", "joao@email.com", "11987654321"));

        mockMvc.perform(post("/api/customers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "João Silva",
                                  "email": "joao@email.com",
                                  "phone": "11987654321",
                                  "password": "securePassword123"
                                }
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldReturnForbiddenWhenBarberPostsBarberWithoutCsrf() throws Exception {
        mockMvc.perform(postBarber().with(user("barber").roles("BARBER")))
                .andExpect(status().isForbidden());

        then(barberService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnOkWhenAnonymousUserListsOfferings() throws Exception {
        mockMvc.perform(get("/api/offerings"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnUnauthorizedWhenAnonymousUserPostsOffering() throws Exception {
        mockMvc.perform(postOffering().with(csrf()))
                .andExpect(status().isUnauthorized());

        then(offeringService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnForbiddenWhenCustomerPostsOffering() throws Exception {
        mockMvc.perform(postOffering().with(user("customer").roles("CUSTOMER")).with(csrf()))
                .andExpect(status().isForbidden());

        then(offeringService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnForbiddenWhenCustomerDeactivatesOffering() throws Exception {
        mockMvc.perform(delete("/api/offerings/1").with(user("customer").roles("CUSTOMER")).with(csrf()))
                .andExpect(status().isForbidden());

        then(offeringService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnUnauthorizedWhenAnonymousUserPostsAppointment() throws Exception {
        mockMvc.perform(postAppointment().with(csrf()))
                .andExpect(status().isUnauthorized());

        then(appointmentService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnForbiddenWhenBarberPostsAppointment() throws Exception {
        mockMvc.perform(postAppointment().with(user("barber").roles("BARBER")).with(csrf()))
                .andExpect(status().isForbidden());

        then(appointmentService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnForbiddenWhenBarberListsCustomerAppointments() throws Exception {
        mockMvc.perform(get("/api/appointments/me").with(user("barber").roles("BARBER")))
                .andExpect(status().isForbidden());

        then(appointmentService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnUnauthorizedWhenAnonymousUserCancelsAppointment() throws Exception {
        mockMvc.perform(patch("/api/appointments/10/cancel").with(csrf()))
                .andExpect(status().isUnauthorized());

        then(appointmentService).shouldHaveNoInteractions();
    }

    @Test
    void shouldAllowAnonymousUserToReadBarbersHoursAndAvailability() throws Exception {
        mockMvc.perform(get("/api/barbers")).andExpect(status().isOk());
        mockMvc.perform(get("/api/business-hours")).andExpect(status().isOk());
        mockMvc.perform(get("/api/barbers/1/availability").param("date", "2026-12-03").param("offeringId", "1"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerReadsBarberAgenda() throws Exception {
        mockMvc.perform(get("/api/appointments/barber").param("date", "2026-12-03")
                        .with(user("customer").roles("CUSTOMER")))
                .andExpect(status().isForbidden());

        then(appointmentService).shouldHaveNoInteractions();
    }

    @Test
    void shouldReturnUnauthorizedWhenAnonymousUserPostsBarberEvenThoughListingIsPublic() throws Exception {
        mockMvc.perform(postBarber().with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    private MockHttpServletRequestBuilder postAppointment() {
        return post("/api/appointments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "barberId": 1,
                          "offeringId": 2,
                          "startAt": "2099-12-10T10:00:00-03:00"
                        }
                        """);
    }

    private MockHttpServletRequestBuilder postOffering() {
        return post("/api/offerings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Corte",
                          "durationMinutes": 30,
                          "price": 45.00
                        }
                        """);
    }

    private MockHttpServletRequestBuilder postBarber() {
        return post("/api/barbers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Ana Souza",
                          "email": "ana@email.com",
                          "phone": "11912345678",
                          "cpf": "52998224725",
                          "password": "securePassword123",
                          "birthDate": "1990-05-20"
                        }
                        """);
    }
}
