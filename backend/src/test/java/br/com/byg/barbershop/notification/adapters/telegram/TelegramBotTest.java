package br.com.byg.barbershop.notification.adapters.telegram;

import br.com.byg.barbershop.notification.adapters.telegram.dto.TelegramUpdate;
import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.exceptions.MessageDeliveryException;
import br.com.byg.barbershop.notification.services.ChannelLinkService;
import br.com.byg.barbershop.notification.services.MessageTemplates;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static br.com.byg.barbershop.notification.fixtures.NotificationFixtures.PROPERTIES;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class TelegramBotTest {

    private static final long POLL_TIMEOUT_SECONDS = 25;
    private static final long CHAT_ID = 9876543210L;
    private static final String ADDRESS = Long.toString(CHAT_ID);
    private static final String RAW_TOKEN = "raw_token";
    private static final String WELCOME_TEXT = "Olá! Aqui é a BYG Barbearia.";

    @Mock
    private TelegramClient client;

    @Mock
    private ChannelLinkService linkService;

    @Mock
    private MessageTemplates templates;

    private TelegramBot bot;

    @BeforeEach
    void setUp() {
        bot = new TelegramBot(client, linkService, templates, PROPERTIES);
    }

    @Test
    void shouldIssueATelegramLinkTokenAndSendTheWelcomeMessageToAPrivateChat() {
        given(client.getUpdates(0, POLL_TIMEOUT_SECONDS)).willReturn(List.of(update(1, CHAT_ID, "private")));
        given(linkService.issueToken(Channel.TELEGRAM, ADDRESS)).willReturn(RAW_TOKEN);
        given(templates.welcome(RAW_TOKEN)).willReturn(WELCOME_TEXT);

        bot.poll();

        then(linkService).should().issueToken(Channel.TELEGRAM, ADDRESS);
        then(templates).should().welcome(RAW_TOKEN);
        then(client).should().sendMessage(ADDRESS, WELCOME_TEXT);
    }

    @Test
    void shouldIgnoreGroupChatsAndUpdatesWithoutMessages() {
        given(client.getUpdates(0, POLL_TIMEOUT_SECONDS))
                .willReturn(List.of(update(1, -123L, "group"), new TelegramUpdate(2, null)));

        bot.poll();

        then(linkService).shouldHaveNoInteractions();
        then(templates).shouldHaveNoInteractions();
        then(client).should(never()).sendMessage(anyString(), anyString());
    }

    @Test
    void shouldPollFromOnePastTheHighestUpdateIdInAnUnorderedBatch() {
        given(client.getUpdates(0, POLL_TIMEOUT_SECONDS))
                .willReturn(List.of(new TelegramUpdate(9, null), new TelegramUpdate(4, null)));
        given(client.getUpdates(10, POLL_TIMEOUT_SECONDS)).willReturn(List.of());

        bot.poll();
        bot.poll();

        then(client).should().getUpdates(10, POLL_TIMEOUT_SECONDS);
    }

    @Test
    void shouldProcessTheRestOfTheBatchWhenSendingAReplyFails() {
        String secondAddress = Long.toString(CHAT_ID + 1);
        String secondToken = "second_token";
        String secondWelcome = "Boas-vindas";
        given(client.getUpdates(0, POLL_TIMEOUT_SECONDS))
                .willReturn(List.of(update(1, CHAT_ID, "private"), update(2, CHAT_ID + 1, "private")));
        given(linkService.issueToken(Channel.TELEGRAM, ADDRESS)).willReturn(RAW_TOKEN);
        given(linkService.issueToken(Channel.TELEGRAM, secondAddress)).willReturn(secondToken);
        given(templates.welcome(RAW_TOKEN)).willReturn(WELCOME_TEXT);
        given(templates.welcome(secondToken)).willReturn(secondWelcome);
        willThrow(new MessageDeliveryException("Forbidden")).given(client).sendMessage(ADDRESS, WELCOME_TEXT);

        assertThatCode(bot::poll).doesNotThrowAnyException();

        then(client).should().sendMessage(ADDRESS, WELCOME_TEXT);
        then(client).should().sendMessage(secondAddress, secondWelcome);
    }

    @Test
    void shouldSwallowAPollingFailureAndRetryFromTheSameOffset() {
        given(client.getUpdates(0, POLL_TIMEOUT_SECONDS))
                .willThrow(new MessageDeliveryException("Telegram unavailable"))
                .willReturn(List.of());

        assertThatCode(bot::poll).doesNotThrowAnyException();
        bot.poll();

        then(client).should(times(2)).getUpdates(0, POLL_TIMEOUT_SECONDS);
        then(client).should(never()).sendMessage(anyString(), anyString());
        then(linkService).shouldHaveNoInteractions();
    }

    private static TelegramUpdate update(long id, long chatId, String chatType) {
        return new TelegramUpdate(id, new TelegramUpdate.Message(new TelegramUpdate.Chat(chatId, chatType), "/start"));
    }
}
