package br.com.byg.barbershop.notification.services;

import br.com.byg.barbershop.common.exceptions.BusinessRuleException;
import br.com.byg.barbershop.notification.entities.NotificationChannel;
import br.com.byg.barbershop.notification.entities.NotificationLinkToken;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.enums.MessageKind;
import br.com.byg.barbershop.notification.repositories.NotificationChannelRepository;
import br.com.byg.barbershop.notification.repositories.NotificationLinkTokenRepository;
import br.com.byg.barbershop.security.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.CLOCK;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.NOW;
import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.PROPERTIES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;

@ExtendWith(MockitoExtension.class)
class ChannelLinkServiceTest {

    private static final String CHAT_ID = "12345";
    private static final Long USER_ID = 7L;
    private static final String USER_NAME = "João Silva";
    private static final String RAW_TOKEN = "A".repeat(43);
    private static final String INVALID_LINK = "Link do Telegram inválido ou expirado. Envie uma nova mensagem ao bot.";

    @Mock
    private NotificationLinkTokenRepository tokenRepository;

    @Mock
    private NotificationChannelRepository channelRepository;

    @Mock
    private OutboxWriter outboxWriter;

    @Mock
    private MessageTemplates templates;

    @Captor
    private ArgumentCaptor<NotificationLinkToken> tokenCaptor;

    @Captor
    private ArgumentCaptor<NotificationChannel> channelCaptor;

    private ChannelLinkService service;

    @BeforeEach
    void setUp() {
        service = new ChannelLinkService(tokenRepository, channelRepository, outboxWriter, templates, PROPERTIES, CLOCK);
    }

    @Test
    void shouldReplacePreviousChatTokensAndPersistOnlyTheNewTokensSha256Hash() throws NoSuchAlgorithmException {
        String rawToken = service.issueToken(Channel.TELEGRAM, CHAT_ID);

        InOrder order = inOrder(tokenRepository);
        then(tokenRepository).should(order).deleteByChannelAndAddress(Channel.TELEGRAM, CHAT_ID);
        then(tokenRepository).should(order).save(tokenCaptor.capture());
        then(tokenRepository).shouldHaveNoMoreInteractions();

        assertThat(rawToken).matches("[A-Za-z0-9_-]{43}");
        assertThat(Base64.getUrlDecoder().decode(rawToken)).hasSize(32);
        NotificationLinkToken stored = tokenCaptor.getValue();
        assertThat(stored.getTokenHash()).matches("[0-9a-f]{64}").isEqualTo(sha256(rawToken));
        assertThat(stored.getChannel()).isEqualTo(Channel.TELEGRAM);
        assertThat(stored.getAddress()).isEqualTo(CHAT_ID);
        assertThat(stored.getCreatedAt()).isEqualTo(NOW);
        assertThat(stored.getExpiresAt()).isEqualTo(NOW.plus(PROPERTIES.linkTokenTtl()));
    }

    @Test
    void shouldRejectAnUnknownTokenWithoutChangingChannelsOrSendingMessages() throws NoSuchAlgorithmException {
        String hash = sha256(RAW_TOKEN);
        given(tokenRepository.findById(hash)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.link(Role.CUSTOMER, USER_ID, USER_NAME, RAW_TOKEN))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(INVALID_LINK);

        then(tokenRepository).should().findById(hash);
        then(tokenRepository).shouldHaveNoMoreInteractions();
        then(channelRepository).shouldHaveNoInteractions();
        then(outboxWriter).shouldHaveNoInteractions();
    }

    @Test
    void shouldRejectATokenAtItsExpirationTime() throws NoSuchAlgorithmException {
        String hash = sha256(RAW_TOKEN);
        NotificationLinkToken token = NotificationLinkToken.issue(hash, Channel.TELEGRAM, CHAT_ID,
                NOW.minus(PROPERTIES.linkTokenTtl()), PROPERTIES.linkTokenTtl());
        given(tokenRepository.findById(hash)).willReturn(Optional.of(token));

        assertThatThrownBy(() -> service.link(Role.CUSTOMER, USER_ID, USER_NAME, RAW_TOKEN))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(INVALID_LINK);

        then(tokenRepository).should().findById(hash);
        then(tokenRepository).shouldHaveNoMoreInteractions();
        then(channelRepository).shouldHaveNoInteractions();
        then(outboxWriter).shouldHaveNoInteractions();
    }

    @Test
    void shouldConsumeTheTokenReplaceConflictingLinksAndEnqueueAConfirmation() throws NoSuchAlgorithmException {
        String hash = sha256(RAW_TOKEN);
        NotificationLinkToken token = NotificationLinkToken.issue(hash, Channel.TELEGRAM, CHAT_ID, NOW.minusSeconds(30),
                PROPERTIES.linkTokenTtl());
        String linkedText = "Pronto, João!";
        given(tokenRepository.findById(hash)).willReturn(Optional.of(token));
        given(channelRepository.save(any(NotificationChannel.class))).willAnswer(invocation -> invocation.getArgument(0));
        given(templates.channelLinked(USER_NAME)).willReturn(linkedText);

        service.link(Role.CUSTOMER, USER_ID, USER_NAME, RAW_TOKEN);

        InOrder order = inOrder(tokenRepository, channelRepository, outboxWriter);
        then(tokenRepository).should(order).findById(hash);
        then(tokenRepository).should(order).delete(token);
        then(channelRepository).should(order).deleteConflicting(Channel.TELEGRAM, CHAT_ID, Role.CUSTOMER, USER_ID);
        then(channelRepository).should(order).save(channelCaptor.capture());
        NotificationChannel linked = channelCaptor.getValue();
        then(outboxWriter).should(order).enqueue(MessageKind.CHANNEL_LINKED, null, linked, linkedText);
        then(outboxWriter).shouldHaveNoMoreInteractions();

        assertThat(linked.getUserRole()).isEqualTo(Role.CUSTOMER);
        assertThat(linked.getUserId()).isEqualTo(USER_ID);
        assertThat(linked.getChannel()).isEqualTo(Channel.TELEGRAM);
        assertThat(linked.getAddress()).isEqualTo(CHAT_ID);
        assertThat(linked.getLinkedAt()).isEqualTo(NOW);
    }

    private static String sha256(String token) throws NoSuchAlgorithmException {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
