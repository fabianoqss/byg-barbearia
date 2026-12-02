package br.com.byg.barbershop.notification.entities;

import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.enums.OutboxStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;

class OutboxMessageTest {

    private static final Instant SEND_AFTER = NOW.plusSeconds(30);
    private static final Duration RETRY_DELAY = Duration.ofMinutes(1);
    private static final int MAX_ATTEMPTS = 3;

    private final OutboxMessage message = OutboxMessage.pending(MessageKind.APPOINTMENT_REMINDER, 10L,
            Channel.TELEGRAM, "12345", "Lembrete", SEND_AFTER, NOW);

    @Test
    void shouldCreatePendingMessageWithRecipientContentAndTimestamps() {
        assertThat(message.isPending()).isTrue();
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(message.getAppointmentId()).isEqualTo(10L);
        assertThat(message.getKind()).isEqualTo(MessageKind.APPOINTMENT_REMINDER);
        assertThat(message.getChannel()).isEqualTo(Channel.TELEGRAM);
        assertThat(message.getAddress()).isEqualTo("12345");
        assertThat(message.getText()).isEqualTo("Lembrete");
        assertThat(message.getSendAfter()).isEqualTo(SEND_AFTER);
        assertThat(message.getCreatedAt()).isEqualTo(NOW);
        assertThat(message.getAttempts()).isZero();
        assertThat(message.getLastError()).isNull();
        assertThat(message.getSentAt()).isNull();
    }

    @Test
    void shouldRecordSuccessfulAttemptAndClearThePreviousError() {
        message.markFailedAttempt("timeout", SEND_AFTER, MAX_ATTEMPTS, RETRY_DELAY);
        Instant sentAt = SEND_AFTER.plus(RETRY_DELAY);

        message.markSent(sentAt);

        assertThat(message.getAttempts()).isEqualTo(2);
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(message.getSentAt()).isEqualTo(sentAt);
        assertThat(message.getLastError()).isNull();
    }

    @Test
    void shouldRescheduleFailedAttemptsWithLinearBackoff() {
        message.markFailedAttempt("first failure", SEND_AFTER, MAX_ATTEMPTS, RETRY_DELAY);

        assertThat(message.getAttempts()).isEqualTo(1);
        assertThat(message.getSendAfter()).isEqualTo(SEND_AFTER.plusSeconds(60));
        assertThat(message.getLastError()).isEqualTo("first failure");
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.PENDING);

        Instant secondAttemptAt = SEND_AFTER.plusSeconds(75);
        message.markFailedAttempt("second failure", secondAttemptAt, MAX_ATTEMPTS, RETRY_DELAY);

        assertThat(message.getAttempts()).isEqualTo(2);
        assertThat(message.getSendAfter()).isEqualTo(secondAttemptAt.plusSeconds(120));
        assertThat(message.getLastError()).isEqualTo("second failure");
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(message.getSentAt()).isNull();
    }

    @Test
    void shouldMarkMessageFailedAtTheAttemptLimitWithoutReschedulingIt() {
        message.markFailedAttempt("first failure", SEND_AFTER, 2, RETRY_DELAY);
        Instant nextAttempt = message.getSendAfter();

        message.markFailedAttempt("final failure", nextAttempt, 2, RETRY_DELAY);

        assertThat(message.getAttempts()).isEqualTo(2);
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(message.getLastError()).isEqualTo("final failure");
        assertThat(message.getSendAfter()).isEqualTo(nextAttempt);
        assertThat(message.getSentAt()).isNull();
    }

    @Test
    void shouldKeepOnlyTheFirstFiveHundredCharactersOfTheError() {
        String prefix = "a".repeat(499) + "b";

        message.markFailedAttempt(prefix + "truncated", SEND_AFTER, MAX_ATTEMPTS, RETRY_DELAY);

        assertThat(message.getLastError()).isEqualTo(prefix);
    }

    @Test
    void shouldDiscardPendingMessageWithoutRecordingAnAttempt() {
        message.discard();
        message.discard();

        assertThat(message.getStatus()).isEqualTo(OutboxStatus.DISCARDED);
        assertThat(message.getAttempts()).isZero();
        assertThat(message.getSendAfter()).isEqualTo(SEND_AFTER);
    }

    @Test
    void shouldPreserveSentMessageWhenDiscardIsRequested() {
        message.markSent(SEND_AFTER);

        message.discard();

        assertThat(message.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(message.getSentAt()).isEqualTo(SEND_AFTER);
    }

    @Test
    void shouldPreserveFailedMessageWhenDiscardIsRequested() {
        message.markFailedAttempt("rejected", SEND_AFTER, 1, RETRY_DELAY);

        message.discard();

        assertThat(message.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(message.getLastError()).isEqualTo("rejected");
    }
}
