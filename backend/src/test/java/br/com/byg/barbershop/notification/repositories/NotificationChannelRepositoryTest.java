package br.com.byg.barbershop.notification.repositories;

import br.com.byg.barbershop.TestcontainersConfiguration;
import br.com.byg.barbershop.notification.entities.NotificationChannel;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.security.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = NONE)
class NotificationChannelRepositoryTest {

    @Autowired
    private NotificationChannelRepository repository;

    @Test
    void shouldDeleteBothTheChatAndUserConflictsAndPreserveUnrelatedLinks() {
        repository.save(channel(Role.BARBER, 9L, "101"));
        repository.save(channel(Role.CUSTOMER, 7L, "102"));
        NotificationChannel sameIdDifferentRole = repository.save(channel(Role.BARBER, 7L, "103"));
        NotificationChannel differentUser = repository.save(channel(Role.CUSTOMER, 8L, "104"));

        repository.deleteConflicting(Channel.TELEGRAM, "101", Role.CUSTOMER, 7L);

        assertThat(repository.findAll()).extracting(NotificationChannel::getId)
                .containsExactlyInAnyOrder(sameIdDifferentRole.getId(), differentUser.getId());
        NotificationChannel replacement = repository.saveAndFlush(channel(Role.CUSTOMER, 7L, "101"));
        assertThat(repository.findByUserRoleAndUserId(Role.CUSTOMER, 7L))
                .extracting(NotificationChannel::getId)
                .containsExactly(replacement.getId());
    }

    @Test
    void shouldEnforceOneTelegramChatPerUser() {
        repository.saveAndFlush(channel(Role.CUSTOMER, 7L, "101"));

        assertThatThrownBy(() -> repository.saveAndFlush(channel(Role.CUSTOMER, 7L, "102")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_notification_channel_user");
    }

    @Test
    void shouldEnforceOneUserPerTelegramChatAcrossRoles() {
        repository.saveAndFlush(channel(Role.CUSTOMER, 7L, "101"));

        assertThatThrownBy(() -> repository.saveAndFlush(channel(Role.BARBER, 7L, "101")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_notification_channel_address");
    }

    private static NotificationChannel channel(Role role, Long userId, String address) {
        return NotificationChannel.link(role, userId, Channel.TELEGRAM, address, NOW);
    }
}
