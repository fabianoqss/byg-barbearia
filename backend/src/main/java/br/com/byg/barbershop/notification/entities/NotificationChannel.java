package br.com.byg.barbershop.notification.entities;

import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.security.enums.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationChannel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Role userRole;

    private Long userId;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private String address;
    private Instant linkedAt;

    public static NotificationChannel link(Role userRole, Long userId, Channel channel, String address, Instant now) {
        NotificationChannel notificationChannel = new NotificationChannel();
        notificationChannel.userRole = userRole;
        notificationChannel.userId = userId;
        notificationChannel.channel = channel;
        notificationChannel.address = address;
        notificationChannel.linkedAt = now;
        return notificationChannel;
    }
}
