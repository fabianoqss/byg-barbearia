package br.com.byg.barbershop.notification.repositories;

import br.com.byg.barbershop.notification.entities.NotificationChannel;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.security.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NotificationChannelRepository extends JpaRepository<NotificationChannel, Long> {

    List<NotificationChannel> findByUserRoleAndUserId(Role userRole, Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from NotificationChannel c
            where c.channel = :channel
              and (c.address = :address or (c.userRole = :userRole and c.userId = :userId))
            """)
    void deleteConflicting(Channel channel, String address, Role userRole, Long userId);
}
