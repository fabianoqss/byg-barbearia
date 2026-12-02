package br.com.byg.barbershop.notification.listeners;

import br.com.byg.barbershop.appointment.events.AppointmentCancelled;
import br.com.byg.barbershop.appointment.events.AppointmentCreated;
import br.com.byg.barbershop.notification.config.NotificationProperties;
import br.com.byg.barbershop.notification.entities.NotificationChannel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.repositories.NotificationChannelRepository;
import br.com.byg.barbershop.notification.services.MessageTemplates;
import br.com.byg.barbershop.notification.services.OutboxWriter;
import br.com.byg.barbershop.security.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class AppointmentNotificationListener {

    private final NotificationChannelRepository channelRepository;
    private final OutboxWriter outboxWriter;
    private final MessageTemplates messageTemplates;
    private final NotificationProperties properties;
    private final Clock clock;

    @EventListener
    public void onAppointmentCreated(AppointmentCreated event) {
        Instant reminderAt = event.startAt().minus(properties.reminderBefore());
        boolean reminderInFuture = reminderAt.isAfter(Instant.now(clock));
        for (NotificationChannel customer : channels(Role.CUSTOMER, event.customerId())) {
            outboxWriter.enqueue(MessageKind.APPOINTMENT_CONFIRMATION, event.appointmentId(), customer,
                    messageTemplates.confirmation(event));
            if (reminderInFuture) {
                outboxWriter.enqueueAt(MessageKind.APPOINTMENT_REMINDER, event.appointmentId(), customer,
                        messageTemplates.reminder(event), reminderAt);
            }
        }
        for (NotificationChannel barber : channels(Role.BARBER, event.barberId())) {
            outboxWriter.enqueue(MessageKind.BARBER_NEW_APPOINTMENT, event.appointmentId(), barber,
                    messageTemplates.barberNewAppointment(event));
        }
    }

    @EventListener
    public void onAppointmentCancelled(AppointmentCancelled event) {
        outboxWriter.discardPending(event.appointmentId(), MessageKind.APPOINTMENT_REMINDER);
        for (NotificationChannel customer : channels(Role.CUSTOMER, event.customerId())) {
            outboxWriter.enqueue(MessageKind.APPOINTMENT_CANCELLATION, event.appointmentId(), customer,
                    messageTemplates.customerCancellation(event));
        }
        for (NotificationChannel barber : channels(Role.BARBER, event.barberId())) {
            outboxWriter.enqueue(MessageKind.BARBER_APPOINTMENT_CANCELLED, event.appointmentId(), barber,
                    messageTemplates.barberAppointmentCancelled(event));
        }
    }

    private List<NotificationChannel> channels(Role role, Long userId) {
        return channelRepository.findByUserRoleAndUserId(role, userId);
    }
}
