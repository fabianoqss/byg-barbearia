package br.com.byg.barbershop.notification.services;

import br.com.byg.barbershop.appointment.events.AppointmentCancelled;
import br.com.byg.barbershop.appointment.events.AppointmentCreated;
import br.com.byg.barbershop.appointment.fixtures.BusinessHoursFixtures;
import br.com.byg.barbershop.security.enums.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.PROPERTIES;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.SITE_URL;
import static org.assertj.core.api.Assertions.assertThat;

class MessageTemplatesTest {

    private static final Instant START = Instant.parse("2026-12-03T18:00:00Z");
    private static final String LOCAL_DATE_TIME = "03/12 às 15:00";

    private final MessageTemplates templates = new MessageTemplates(PROPERTIES, BusinessHoursFixtures.properties());

    @Test
    void shouldFormatAppointmentDatesAndTimesInRecife() {
        AppointmentCreated created = new AppointmentCreated(10L, 7L, "João Silva", 3L, "Ana Souza", "Corte",
                START, START.plusSeconds(1800));
        AppointmentCancelled cancelled = cancellationBy(Role.CUSTOMER);

        assertThat(templates.confirmation(created)).contains(LOCAL_DATE_TIME, "Corte com Ana Souza");
        assertThat(templates.reminder(created)).contains("hoje às 15:00", "Corte com Ana Souza");
        assertThat(templates.barberNewAppointment(created)).contains(LOCAL_DATE_TIME, "João Silva", "Corte");
        assertThat(templates.customerCancellation(cancelled)).contains(LOCAL_DATE_TIME);
        assertThat(templates.barberAppointmentCancelled(cancelled)).contains(LOCAL_DATE_TIME, "João Silva", "Corte");
    }

    @Test
    void shouldIncludeTheBookingLinkWithTheRawTokenInTheWelcomeMessage() {
        assertThat(templates.welcome("a-token_123"))
                .contains(SITE_URL + "/agendar?vincular=a-token_123");
    }

    @Test
    void shouldAttributeCancellationToTheBarbershopOnlyWhenTheBarberCancels() {
        assertThat(templates.customerCancellation(cancellationBy(Role.BARBER)))
                .contains("Seu agendamento foi cancelado pela barbearia.");
        assertThat(templates.customerCancellation(cancellationBy(Role.CUSTOMER)))
                .contains("Seu agendamento foi cancelado.")
                .doesNotContain("pela barbearia");
    }

    @Test
    void shouldGreetTheUserByFirstNameWhenTheChannelIsLinked() {
        assertThat(templates.channelLinked("  João   da Silva  "))
                .startsWith("Pronto, João!")
                .doesNotContain("da Silva");
    }

    private static AppointmentCancelled cancellationBy(Role role) {
        return new AppointmentCancelled(10L, 7L, "João Silva", 3L, "Ana Souza", "Corte", START, role);
    }
}
