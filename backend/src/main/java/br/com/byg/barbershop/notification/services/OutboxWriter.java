package br.com.byg.barbershop.notification.services;

import br.com.byg.barbershop.notification.entities.NotificationChannel;
import br.com.byg.barbershop.notification.entities.OutboxMessage;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.repositories.OutboxMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class OutboxWriter {

    private final OutboxMessageRepository outboxMessageRepository;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(MessageKind kind, Long appointmentId, NotificationChannel recipient, String text) {
        enqueueAt(kind, appointmentId, recipient, text, Instant.now(clock));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueueAt(MessageKind kind, Long appointmentId, NotificationChannel recipient, String text,
                          Instant sendAfter) {
        outboxMessageRepository.save(OutboxMessage.pending(kind, appointmentId, recipient.getChannel(),
                recipient.getAddress(), text, sendAfter, Instant.now(clock)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void discardPending(Long appointmentId, MessageKind kind) {
        outboxMessageRepository.findPendingByAppointmentIdAndKind(appointmentId, kind)
                .forEach(OutboxMessage::discard);
    }
}
