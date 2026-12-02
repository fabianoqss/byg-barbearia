package br.com.byg.barbershop.notification.entities;

import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.enums.OutboxStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "notification_outbox")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxMessage {

    private static final int MAX_ERROR_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long appointmentId;

    @Enumerated(EnumType.STRING)
    private MessageKind kind;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private String address;

    @Column(name = "message")
    private String text;

    @Enumerated(EnumType.STRING)
    private OutboxStatus status;

    private Instant sendAfter;
    private int attempts;
    private String lastError;
    private Instant createdAt;
    private Instant sentAt;

    public static OutboxMessage pending(MessageKind kind, Long appointmentId, Channel channel, String address,
                                        String text, Instant sendAfter, Instant now) {
        OutboxMessage message = new OutboxMessage();
        message.kind = kind;
        message.appointmentId = appointmentId;
        message.channel = channel;
        message.address = address;
        message.text = text;
        message.status = OutboxStatus.PENDING;
        message.sendAfter = sendAfter;
        message.createdAt = now;
        return message;
    }

    public boolean isPending() {
        return status == OutboxStatus.PENDING;
    }

    public boolean isDue(Instant now) {
        return isPending() && !sendAfter.isAfter(now);
    }

    public void markSent(Instant now) {
        attempts++;
        status = OutboxStatus.SENT;
        sentAt = now;
        lastError = null;
    }

    public void markFailedAttempt(String error, Instant now, int maxAttempts, Duration retryDelay) {
        attempts++;
        lastError = error == null ? null : error.substring(0, Math.min(error.length(), MAX_ERROR_LENGTH));
        if (attempts >= maxAttempts) {
            status = OutboxStatus.FAILED;
        } else {
            sendAfter = now.plus(retryDelay.multipliedBy(attempts));
        }
    }

    public void discard() {
        if (isPending()) {
            status = OutboxStatus.DISCARDED;
        }
    }
}
