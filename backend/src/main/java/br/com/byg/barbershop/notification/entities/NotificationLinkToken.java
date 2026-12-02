package br.com.byg.barbershop.notification.entities;

import br.com.byg.barbershop.notification.enums.Channel;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationLinkToken {

    @Id
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private String address;
    private Instant createdAt;
    private Instant expiresAt;

    public static NotificationLinkToken issue(String tokenHash, Channel channel, String address, Instant now,
                                              Duration ttl) {
        NotificationLinkToken token = new NotificationLinkToken();
        token.tokenHash = tokenHash;
        token.channel = channel;
        token.address = address;
        token.createdAt = now;
        token.expiresAt = now.plus(ttl);
        return token;
    }

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }
}
