package br.com.byg.barbershop.notification.services;

import br.com.byg.barbershop.common.exceptions.BusinessRuleException;
import br.com.byg.barbershop.notification.config.NotificationProperties;
import br.com.byg.barbershop.notification.entities.NotificationChannel;
import br.com.byg.barbershop.notification.entities.NotificationLinkToken;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.repositories.NotificationChannelRepository;
import br.com.byg.barbershop.notification.repositories.NotificationLinkTokenRepository;
import br.com.byg.barbershop.security.enums.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelLinkService {

    private static final int TOKEN_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final NotificationLinkTokenRepository linkTokenRepository;
    private final NotificationChannelRepository channelRepository;
    private final OutboxWriter outboxWriter;
    private final MessageTemplates messageTemplates;
    private final NotificationProperties properties;
    private final Clock clock;

    @Transactional
    public String issueToken(Channel channel, String address) {
        linkTokenRepository.deleteByChannelAndAddress(channel, address);
        String rawToken = newRawToken();
        linkTokenRepository.save(NotificationLinkToken.issue(hash(rawToken), channel, address, Instant.now(clock),
                properties.linkTokenTtl()));
        return rawToken;
    }

    @Transactional
    public void link(Role userRole, Long userId, String userName, String rawToken) {
        Instant now = Instant.now(clock);
        NotificationLinkToken token = linkTokenRepository.findById(hash(rawToken))
                .filter(found -> !found.isExpired(now))
                .orElseThrow(() -> new BusinessRuleException(
                        "Link do Telegram inválido ou expirado. Envie uma nova mensagem ao bot."));
        linkTokenRepository.delete(token);
        channelRepository.deleteConflicting(token.getChannel(), token.getAddress(), userRole, userId);
        NotificationChannel channel = channelRepository.save(
                NotificationChannel.link(userRole, userId, token.getChannel(), token.getAddress(), now));
        outboxWriter.enqueue(MessageKind.CHANNEL_LINKED, null, channel, messageTemplates.channelLinked(userName));
        log.info("Notification channel {} linked for {} {}", channel.getChannel(), userRole, userId);
    }

    @Transactional
    public int deleteExpiredTokens() {
        return linkTokenRepository.deleteExpired(Instant.now(clock));
    }

    private static String newRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
