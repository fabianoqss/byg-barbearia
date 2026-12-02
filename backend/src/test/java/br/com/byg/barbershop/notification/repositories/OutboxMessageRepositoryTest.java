package br.com.byg.barbershop.notification.repositories;

import br.com.byg.barbershop.TestcontainersConfiguration;
import br.com.byg.barbershop.appointment.entities.Appointment;
import br.com.byg.barbershop.barber.entities.Barber;
import br.com.byg.barbershop.customer.entities.Customer;
import br.com.byg.barbershop.notification.entities.OutboxMessage;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.offering.entities.Offering;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = NONE)
class OutboxMessageRepositoryTest {

    @Autowired
    private OutboxMessageRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void shouldReturnOnlyDuePendingIdsOrderedBySendTime() {
        OutboxMessage dueNow = channelLinkedAt(NOW);
        OutboxMessage dueEarlier = channelLinkedAt(NOW.minusSeconds(60));
        OutboxMessage dueNext = channelLinkedAt(NOW.plusSeconds(1));
        OutboxMessage sent = channelLinkedAt(NOW.minusSeconds(240));
        OutboxMessage failed = channelLinkedAt(NOW.minusSeconds(300));
        OutboxMessage discarded = channelLinkedAt(NOW.minusSeconds(360));
        sent.markSent(NOW);
        failed.markFailedAttempt("failure", NOW, 1, Duration.ofMinutes(1));
        discarded.discard();
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findDueIds(NOW, PageRequest.ofSize(10)))
                .containsExactly(dueEarlier.getId(), dueNow.getId());
        assertThat(repository.findDueIds(NOW, PageRequest.ofSize(1))).containsExactly(dueEarlier.getId());
        assertThat(repository.findDueIds(NOW.plusSeconds(1), PageRequest.ofSize(10)))
                .containsExactly(dueEarlier.getId(), dueNow.getId(), dueNext.getId());
    }

    @Test
    void shouldReturnOnlyPendingMessagesForTheRequestedAppointmentAndKind() {
        Customer customer = entityManager.persist(new Customer(null, "João", "joao@example.com",
                "11910000001", "{bcrypt}hash"));
        Barber barber = entityManager.persist(new Barber(null, "Ana", "ana@example.com", "11900000001",
                "52998224725", LocalDate.of(1990, 5, 20), "{bcrypt}hash"));
        Offering haircut = entityManager.persist(new Offering(null, "Corte", 30, new BigDecimal("45.00"), true));
        Instant start = Instant.parse("2026-12-03T18:00:00Z");
        Long appointmentId = entityManager.persistAndGetId(Appointment.schedule(customer, barber, haircut, start, NOW),
                Long.class);
        Long otherAppointmentId = entityManager.persistAndGetId(
                Appointment.schedule(customer, barber, haircut, start.plusSeconds(3600), NOW), Long.class);
        OutboxMessage pending = persistMessage(appointmentId, MessageKind.APPOINTMENT_REMINDER, start.minusSeconds(3600));
        OutboxMessage discarded = persistMessage(appointmentId, MessageKind.APPOINTMENT_REMINDER, start.minusSeconds(3600));
        discarded.discard();
        persistMessage(appointmentId, MessageKind.APPOINTMENT_CONFIRMATION, NOW);
        persistMessage(otherAppointmentId, MessageKind.APPOINTMENT_REMINDER, start);
        channelLinkedAt(NOW);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findPendingByAppointmentIdAndKind(appointmentId, MessageKind.APPOINTMENT_REMINDER))
                .extracting(OutboxMessage::getId)
                .containsExactly(pending.getId());
    }

    private OutboxMessage channelLinkedAt(Instant sendAfter) {
        return persistMessage(null, MessageKind.CHANNEL_LINKED, sendAfter);
    }

    private OutboxMessage persistMessage(Long appointmentId, MessageKind kind, Instant sendAfter) {
        return entityManager.persist(OutboxMessage.pending(kind, appointmentId, Channel.TELEGRAM, "101",
                "Mensagem de teste", sendAfter, NOW.minusSeconds(600)));
    }
}
