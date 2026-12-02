package br.com.byg.barbershop.notification.listeners;

import br.com.byg.barbershop.TestcontainersConfiguration;
import br.com.byg.barbershop.appointment.config.SchedulingConfig;
import br.com.byg.barbershop.appointment.dto.request.AppointmentRequestDTO;
import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.appointment.enums.AppointmentStatus;
import br.com.byg.barbershop.appointment.services.AppointmentService;
import br.com.byg.barbershop.appointment.services.BusinessHoursService;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.notification.config.NotificationConfig;
import br.com.byg.barbershop.notification.entities.NotificationChannel;
import br.com.byg.barbershop.notification.entities.OutboxMessage;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.enums.OutboxStatus;
import br.com.byg.barbershop.notification.repositories.OutboxMessageRepository;
import br.com.byg.barbershop.notification.services.MessageTemplates;
import br.com.byg.barbershop.notification.services.OutboxWriter;
import br.com.byg.barbershop.offering.entities.Offering;
import br.com.byg.barbershop.security.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.transaction.TestTransaction;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.CLOCK;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

@DataJpaTest(properties = {"byg.notification.reminder-before=1h", "byg.notification.telegram.enabled=false"})
@Import({TestcontainersConfiguration.class, AppointmentNotificationIntegrationTest.FixedClockConfiguration.class,
        SchedulingConfig.class, NotificationConfig.class, AppointmentService.class, BusinessHoursService.class,
        AppointmentNotificationListener.class, OutboxWriter.class, MessageTemplates.class})
@AutoConfigureTestDatabase(replace = NONE)
class AppointmentNotificationIntegrationTest {

    private static final OffsetDateTime START = OffsetDateTime.parse("2026-12-03T15:00:00-03:00");
    private static final Instant REMINDER_AT = Instant.parse("2026-12-03T17:00:00Z");
    private static final String CUSTOMER_CHAT = "101";
    private static final String BARBER_CHAT = "201";

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private OutboxMessageRepository outboxRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Long customerId;
    private Long barberId;
    private Long offeringId;

    @BeforeEach
    void setUp() {
        customerId = entityManager.persistAndGetId(new Customer(null, "João Silva", "joao@example.com",
                "11910000001", "{bcrypt}hash"), Long.class);
        barberId = entityManager.persistAndGetId(new Barber(null, "Ana Souza", "ana@example.com", "11900000001",
                "52998224725", LocalDate.of(1990, 5, 20), "{bcrypt}hash"), Long.class);
        offeringId = entityManager.persistAndGetId(
                new Offering(null, "Corte", 30, new BigDecimal("45.00"), true), Long.class);
        entityManager.persist(NotificationChannel.link(Role.CUSTOMER, customerId, Channel.TELEGRAM, CUSTOMER_CHAT, NOW));
        entityManager.persist(NotificationChannel.link(Role.BARBER, barberId, Channel.TELEGRAM, BARBER_CHAT, NOW));
    }

    @Test
    void shouldPersistAppointmentNotificationsAndDiscardTheReminderOnCancellation() {
        Long appointmentId = createAppointment();
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(Appointment.class, appointmentId).getStatus())
                .isEqualTo(AppointmentStatus.SCHEDULED);
        assertThat(outboxRepository.findAll())
                .allSatisfy(message -> {
                    assertThat(message.getAppointmentId()).isEqualTo(appointmentId);
                    assertThat(message.getChannel()).isEqualTo(Channel.TELEGRAM);
                })
                .extracting(OutboxMessage::getKind, OutboxMessage::getAddress,
                        OutboxMessage::getStatus, OutboxMessage::getSendAfter)
                .containsExactlyInAnyOrder(
                        tuple(MessageKind.APPOINTMENT_CONFIRMATION, CUSTOMER_CHAT, OutboxStatus.PENDING, NOW),
                        tuple(MessageKind.APPOINTMENT_REMINDER, CUSTOMER_CHAT, OutboxStatus.PENDING, REMINDER_AT),
                        tuple(MessageKind.BARBER_NEW_APPOINTMENT, BARBER_CHAT, OutboxStatus.PENDING, NOW));

        appointmentService.cancelAppointment(barberId, Role.BARBER, appointmentId);
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(Appointment.class, appointmentId).getStatus())
                .isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(outboxRepository.findAll())
                .allSatisfy(message -> {
                    assertThat(message.getAppointmentId()).isEqualTo(appointmentId);
                    assertThat(message.getChannel()).isEqualTo(Channel.TELEGRAM);
                })
                .extracting(OutboxMessage::getKind, OutboxMessage::getAddress,
                        OutboxMessage::getStatus, OutboxMessage::getSendAfter)
                .containsExactlyInAnyOrder(
                        tuple(MessageKind.APPOINTMENT_CONFIRMATION, CUSTOMER_CHAT, OutboxStatus.PENDING, NOW),
                        tuple(MessageKind.APPOINTMENT_REMINDER, CUSTOMER_CHAT, OutboxStatus.DISCARDED, REMINDER_AT),
                        tuple(MessageKind.BARBER_NEW_APPOINTMENT, BARBER_CHAT, OutboxStatus.PENDING, NOW),
                        tuple(MessageKind.APPOINTMENT_CANCELLATION, CUSTOMER_CHAT, OutboxStatus.PENDING, NOW),
                        tuple(MessageKind.BARBER_APPOINTMENT_CANCELLED, BARBER_CHAT, OutboxStatus.PENDING, NOW));
    }

    @Test
    void shouldRollBackTheAppointmentAndItsOutboxMessagesTogether() {
        Long appointmentId = createAppointment();
        assertThat(outboxRepository.findAll()).hasSize(3);

        TestTransaction.flagForRollback();
        TestTransaction.end();
        TestTransaction.start();

        assertThat(entityManager.find(Appointment.class, appointmentId)).isNull();
        assertThat(outboxRepository.findAll()).isEmpty();
    }

    private Long createAppointment() {
        return appointmentService.createAppointment(customerId, new AppointmentRequestDTO(barberId, offeringId, START))
                .id();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {

        @Bean
        Clock fixedClock() {
            return CLOCK;
        }
    }
}
