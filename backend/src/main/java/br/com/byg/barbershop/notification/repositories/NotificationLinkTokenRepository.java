package br.com.byg.barbershop.notification.repositories;

import br.com.byg.barbershop.notification.entities.NotificationLinkToken;
import br.com.byg.barbershop.notification.enums.Channel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface NotificationLinkTokenRepository extends JpaRepository<NotificationLinkToken, String> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from NotificationLinkToken t where t.channel = :channel and t.address = :address")
    void deleteByChannelAndAddress(Channel channel, String address);

    @Modifying
    @Query("delete from NotificationLinkToken t where t.expiresAt <= :now")
    int deleteExpired(Instant now);
}
