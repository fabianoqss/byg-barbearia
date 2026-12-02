package br.com.byg.barbershop.notification.listeners;

import br.com.byg.barbershop.appointment.events.AppointmentCancelled;
import br.com.byg.barbershop.appointment.events.AppointmentCreated;
import br.com.byg.barbershop.notification.entities.NotificationChannel;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.repositories.NotificationChannelRepository;
import br.com.byg.barbershop.notification.services.MessageTemplates;
import br.com.byg.barbershop.notification.services.OutboxWriter;
import br.com.byg.barbershop.security.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.CLOCK;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.NOW;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.PROPERTIES;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class AppointmentNotificationListenerTest {

    private static final Long APPOINTMENT_ID = 10L;
    private static final Long CUSTOMER_ID = 7L;
    private static final Long BARBER_ID = 3L;
    private static final Instant START = Instant.parse("2026-12-03T18:00:00Z");

    @Mock
    private NotificationChannelRepository channelRepository;

    @Mock
    private OutboxWriter outboxWriter;

    @Mock
    private MessageTemplates templates;

    private AppointmentNotificationListener listener;

    @BeforeEach
    void setUp() {
        listener = new AppointmentNotificationListener(channelRepository, outboxWriter, templates, PROPERTIES, CLOCK);
    }

    @Test
    void shouldEnqueueConfirmationReminderAndBarberNoticeForEachLinkedRecipient() {
        AppointmentCreated event = appointmentCreatedAt(START);
        NotificationChannel firstCustomerChannel = channel(Role.CUSTOMER, CUSTOMER_ID, "101");
        NotificationChannel secondCustomerChannel = channel(Role.CUSTOMER, CUSTOMER_ID, "102");
        NotificationChannel firstBarberChannel = channel(Role.BARBER, BARBER_ID, "201");
        NotificationChannel secondBarberChannel = channel(Role.BARBER, BARBER_ID, "202");
        List<NotificationChannel> customerChannels = List.of(firstCustomerChannel, secondCustomerChannel);
        List<NotificationChannel> barberChannels = List.of(firstBarberChannel, secondBarberChannel);
        given(channelRepository.findByUserRoleAndUserId(Role.CUSTOMER, CUSTOMER_ID)).willReturn(customerChannels);
        given(channelRepository.findByUserRoleAndUserId(Role.BARBER, BARBER_ID)).willReturn(barberChannels);
        given(templates.confirmation(event)).willReturn("Confirmação");
        given(templates.reminder(event)).willReturn("Lembrete");
        given(templates.barberNewAppointment(event)).willReturn("Novo agendamento");

        listener.onAppointmentCreated(event);

        Instant reminderAt = START.minus(PROPERTIES.reminderBefore());
        for (NotificationChannel customer : customerChannels) {
            then(outboxWriter).should().enqueue(MessageKind.APPOINTMENT_CONFIRMATION, APPOINTMENT_ID, customer,
                    "Confirmação");
            then(outboxWriter).should().enqueueAt(MessageKind.APPOINTMENT_REMINDER, APPOINTMENT_ID, customer,
                    "Lembrete", reminderAt);
        }
        for (NotificationChannel barber : barberChannels) {
            then(outboxWriter).should().enqueue(MessageKind.BARBER_NEW_APPOINTMENT, APPOINTMENT_ID, barber,
                    "Novo agendamento");
        }
        then(outboxWriter).shouldHaveNoMoreInteractions();
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, 0})
    void shouldSkipTheReminderWhenItWouldBeDueNowOrInThePast(long reminderOffsetSeconds) {
        Instant startAt = NOW.plus(PROPERTIES.reminderBefore()).plusSeconds(reminderOffsetSeconds);
        AppointmentCreated event = appointmentCreatedAt(startAt);
        NotificationChannel customer = channel(Role.CUSTOMER, CUSTOMER_ID, "101");
        given(channelRepository.findByUserRoleAndUserId(Role.CUSTOMER, CUSTOMER_ID)).willReturn(List.of(customer));
        given(channelRepository.findByUserRoleAndUserId(Role.BARBER, BARBER_ID)).willReturn(List.of());
        given(templates.confirmation(event)).willReturn("Confirmação");

        listener.onAppointmentCreated(event);

        then(outboxWriter).should().enqueue(MessageKind.APPOINTMENT_CONFIRMATION, APPOINTMENT_ID, customer,
                "Confirmação");
        then(outboxWriter).shouldHaveNoMoreInteractions();
    }

    @Test
    void shouldEnqueueNothingWhenTheAppointmentHasNoLinkedRecipients() {
        givenNoLinkedRecipients();

        listener.onAppointmentCreated(appointmentCreatedAt(START));

        then(outboxWriter).shouldHaveNoInteractions();
        then(templates).shouldHaveNoInteractions();
    }

    @Test
    void shouldDiscardThePendingReminderAndEnqueueCancellationNoticesForBothRecipients() {
        AppointmentCancelled event = cancellation();
        NotificationChannel customer = channel(Role.CUSTOMER, CUSTOMER_ID, "101");
        NotificationChannel barber = channel(Role.BARBER, BARBER_ID, "201");
        given(channelRepository.findByUserRoleAndUserId(Role.CUSTOMER, CUSTOMER_ID)).willReturn(List.of(customer));
        given(channelRepository.findByUserRoleAndUserId(Role.BARBER, BARBER_ID)).willReturn(List.of(barber));
        given(templates.customerCancellation(event)).willReturn("Seu agendamento foi cancelado");
        given(templates.barberAppointmentCancelled(event)).willReturn("Cancelado: João");

        listener.onAppointmentCancelled(event);

        then(outboxWriter).should().discardPending(APPOINTMENT_ID, MessageKind.APPOINTMENT_REMINDER);
        then(outboxWriter).should().enqueue(MessageKind.APPOINTMENT_CANCELLATION, APPOINTMENT_ID, customer,
                "Seu agendamento foi cancelado");
        then(outboxWriter).should().enqueue(MessageKind.BARBER_APPOINTMENT_CANCELLED, APPOINTMENT_ID, barber,
                "Cancelado: João");
        then(outboxWriter).shouldHaveNoMoreInteractions();
    }

    @Test
    void shouldDiscardThePendingReminderEvenWhenNoRecipientsAreLinkedAnymore() {
        givenNoLinkedRecipients();

        listener.onAppointmentCancelled(cancellation());

        then(outboxWriter).should().discardPending(APPOINTMENT_ID, MessageKind.APPOINTMENT_REMINDER);
        then(outboxWriter).shouldHaveNoMoreInteractions();
        then(templates).shouldHaveNoInteractions();
    }

    private void givenNoLinkedRecipients() {
        given(channelRepository.findByUserRoleAndUserId(Role.CUSTOMER, CUSTOMER_ID)).willReturn(List.of());
        given(channelRepository.findByUserRoleAndUserId(Role.BARBER, BARBER_ID)).willReturn(List.of());
    }

    private static AppointmentCreated appointmentCreatedAt(Instant startAt) {
        return new AppointmentCreated(APPOINTMENT_ID, CUSTOMER_ID, "João Silva", BARBER_ID, "Ana Souza", "Corte",
                startAt, startAt.plusSeconds(1800));
    }

    private static AppointmentCancelled cancellation() {
        return new AppointmentCancelled(APPOINTMENT_ID, CUSTOMER_ID, "João Silva", BARBER_ID, "Ana Souza", "Corte",
                START, Role.BARBER);
    }

    private static NotificationChannel channel(Role role, Long userId, String address) {
        return NotificationChannel.link(role, userId, Channel.TELEGRAM, address, NOW);
    }
}
