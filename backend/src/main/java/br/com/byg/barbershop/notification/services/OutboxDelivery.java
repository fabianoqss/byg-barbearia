package br.com.byg.barbershop.notification.services;

import br.com.byg.barbershop.notification.config.NotificationProperties;
import br.com.byg.barbershop.notification.entities.OutboxMessage;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.exceptions.MessageDeliveryException;
import br.com.byg.barbershop.notification.ports.MessageSender;
import br.com.byg.barbershop.notification.repositories.OutboxMessageRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class OutboxDelivery {

    private final OutboxMessageRepository outboxMessageRepository;
    private final Map<Channel, MessageSender> senders;
    private final NotificationProperties properties;
    private final Clock clock;

    public OutboxDelivery(OutboxMessageRepository outboxMessageRepository, List<MessageSender> senders,
                          NotificationProperties properties, Clock clock) {
        this.outboxMessageRepository = outboxMessageRepository;
        this.senders = new EnumMap<>(Channel.class);
        senders.forEach(sender -> this.senders.put(sender.channel(), sender));
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public void deliver(Long messageId) {
        Instant now = Instant.now(clock);
        outboxMessageRepository.findByIdForDelivery(messageId)
                .filter(message -> message.isDue(now))
                .ifPresent(message -> send(message, now));
    }

    private void send(OutboxMessage message, Instant now) {
        MessageSender sender = senders.get(message.getChannel());
        try {
            if (sender == null) {
                throw new MessageDeliveryException("No sender configured for channel " + message.getChannel());
            }
            sender.send(message.getAddress(), message.getText());
            message.markSent(now);
        } catch (MessageDeliveryException ex) {
            message.markFailedAttempt(ex.getMessage(), now, properties.maxAttempts(), properties.retryDelay());
            log.warn("Notification {} ({}) failed, attempt {}: {}", message.getId(), message.getKind(),
                    message.getAttempts(), ex.getMessage());
        }
    }
}
