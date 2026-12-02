package br.com.byg.barbershop.notification.services;

import br.com.byg.barbershop.notification.entities.OutboxMessage;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.enums.OutboxStatus;
import br.com.byg.barbershop.notification.exceptions.MessageDeliveryException;
import br.com.byg.barbershop.notification.ports.MessageSender;
import br.com.byg.barbershop.notification.repositories.OutboxMessageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.CLOCK;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.NOW;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.PROPERTIES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class OutboxDeliveryTest {

    private static final Long MESSAGE_ID = 1L;
    private static final String ADDRESS = "12345";
    private static final String TEXT = "Seu agendamento foi confirmado.";

    @Mock
    private OutboxMessageRepository repository;

    @Mock
    private MessageSender sender;

    private final OutboxMessage message = OutboxMessage.pending(MessageKind.APPOINTMENT_CONFIRMATION, 10L,
            Channel.TELEGRAM, ADDRESS, TEXT, NOW.minusSeconds(30), NOW.minusSeconds(30));

    @Test
    void shouldSendThroughTheConfiguredChannelAndMarkTheMessageSent() {
        OutboxDelivery delivery = deliveryWithTelegramSender();
        given(repository.findByIdForDelivery(MESSAGE_ID)).willReturn(Optional.of(message));

        delivery.deliver(MESSAGE_ID);

        then(sender).should().send(ADDRESS, TEXT);
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(message.getAttempts()).isEqualTo(1);
        assertThat(message.getSentAt()).isEqualTo(NOW);
    }

    @Test
    void shouldRecordFailedAttemptWithoutPropagatingDeliveryException() {
        OutboxDelivery delivery = deliveryWithTelegramSender();
        given(repository.findByIdForDelivery(MESSAGE_ID)).willReturn(Optional.of(message));
        willThrow(new MessageDeliveryException("Telegram unavailable")).given(sender).send(ADDRESS, TEXT);

        assertThatCode(() -> delivery.deliver(MESSAGE_ID)).doesNotThrowAnyException();

        then(sender).should().send(ADDRESS, TEXT);
        assertThat(message.getAttempts()).isEqualTo(1);
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(message.getLastError()).isEqualTo("Telegram unavailable");
        assertThat(message.getSendAfter()).isEqualTo(NOW.plus(PROPERTIES.retryDelay()));
        assertThat(message.getSentAt()).isNull();
    }

    @Test
    void shouldCountAMissingChannelSenderAsAFailedAttempt() {
        OutboxDelivery delivery = new OutboxDelivery(repository, List.of(), PROPERTIES, CLOCK);
        given(repository.findByIdForDelivery(MESSAGE_ID)).willReturn(Optional.of(message));

        assertThatCode(() -> delivery.deliver(MESSAGE_ID)).doesNotThrowAnyException();

        assertThat(message.getAttempts()).isEqualTo(1);
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(message.getLastError()).contains("No sender configured", "TELEGRAM");
        assertThat(message.getSendAfter()).isEqualTo(NOW.plus(PROPERTIES.retryDelay()));
    }

    @Test
    void shouldIgnoreAMessageThatIsNoLongerPending() {
        OutboxDelivery delivery = deliveryWithTelegramSender();
        message.discard();
        given(repository.findByIdForDelivery(MESSAGE_ID)).willReturn(Optional.of(message));

        delivery.deliver(MESSAGE_ID);

        then(sender).should(never()).send(anyString(), anyString());
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.DISCARDED);
        assertThat(message.getAttempts()).isZero();
    }

    @Test
    void shouldNotSendAMessageRescheduledToTheFuture() {
        OutboxDelivery delivery = deliveryWithTelegramSender();
        OutboxMessage rescheduled = OutboxMessage.pending(MessageKind.APPOINTMENT_REMINDER, 10L,
                Channel.TELEGRAM, ADDRESS, TEXT, NOW.plusSeconds(60), NOW.minusSeconds(30));
        given(repository.findByIdForDelivery(MESSAGE_ID)).willReturn(Optional.of(rescheduled));

        delivery.deliver(MESSAGE_ID);

        then(sender).should(never()).send(anyString(), anyString());
        assertThat(rescheduled.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(rescheduled.getAttempts()).isZero();
    }

    @Test
    void shouldIgnoreAMissingMessage() {
        OutboxDelivery delivery = deliveryWithTelegramSender();
        given(repository.findByIdForDelivery(MESSAGE_ID)).willReturn(Optional.empty());

        delivery.deliver(MESSAGE_ID);

        then(sender).should(never()).send(anyString(), anyString());
        then(repository).should().findByIdForDelivery(MESSAGE_ID);
        then(repository).shouldHaveNoMoreInteractions();
    }

    private OutboxDelivery deliveryWithTelegramSender() {
        given(sender.channel()).willReturn(Channel.TELEGRAM);
        return new OutboxDelivery(repository, List.of(sender), PROPERTIES, CLOCK);
    }
}
