package br.com.byg.barbershop.notification.adapters.telegram;

import br.com.byg.barbershop.notification.adapters.telegram.dto.TelegramUpdate;
import br.com.byg.barbershop.notification.config.NotificationProperties;
import br.com.byg.barbershop.notification.exceptions.MessageDeliveryException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TelegramClientTest {

    private static final URI API_URL = URI.create("https://api.telegram.example");
    private static final String BOT_TOKEN = "123456:TEST_bot_secret";
    private static final String BOT_PATH = "/bot" + BOT_TOKEN;
    private static final String SEND_MESSAGE_URL = API_URL + BOT_PATH + "/sendMessage";

    private MockRestServiceServer server;
    private TelegramClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TelegramClient(builder,
                new NotificationProperties.Telegram(true, BOT_TOKEN, API_URL, Duration.ofSeconds(25)));
    }

    @Test
    void shouldPostTheChatAndTextWithLinkPreviewsDisabled() {
        server.expect(requestTo(SEND_MESSAGE_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "chat_id": "9876543210",
                          "text": "Olá, João!",
                          "link_preview_options": {"is_disabled": true}
                        }
                        """, JsonCompareMode.STRICT))
                .andRespond(withSuccess("""
                        {"ok": true, "result": {"message_id": 10}}
                        """, MediaType.APPLICATION_JSON));

        client.sendMessage("9876543210", "Olá, João!");

        server.verify();
    }

    @Test
    void shouldReportAnApiRejectionWithoutExposingTheBotToken() {
        server.expect(requestTo(SEND_MESSAGE_URL))
                .andRespond(withSuccess("""
                        {"ok": false, "description": "Bad Request for bot %s"}
                        """.formatted(BOT_TOKEN), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.sendMessage("12345", "Olá"))
                .isInstanceOf(MessageDeliveryException.class)
                .hasMessageContaining("Bad Request for bot ****")
                .hasMessageNotContaining(BOT_TOKEN);
        server.verify();
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"FORBIDDEN", "INTERNAL_SERVER_ERROR"})
    void shouldWrapHttpErrorsAndRedactTheBotTokenFromTheException(HttpStatus status) {
        server.expect(requestTo(SEND_MESSAGE_URL))
                .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"ok": false, "description": "Failure for bot %s"}
                                """.formatted(BOT_TOKEN)));

        assertThatThrownBy(() -> client.sendMessage("12345", "Olá"))
                .isInstanceOf(MessageDeliveryException.class)
                .hasMessageContaining(Integer.toString(status.value()))
                .hasMessageContaining("****")
                .hasMessageNotContaining(BOT_TOKEN);
        server.verify();
    }

    @Test
    void shouldParseUpdatesAndIgnoreUnknownFieldsAtEachLevel() {
        server.expect(request -> assertThat(request.getURI().getPath()).isEqualTo(BOT_PATH + "/getUpdates"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("offset", "17"))
                .andExpect(queryParam("timeout", "25"))
                .andRespond(withSuccess("""
                        {
                          "ok": true,
                          "extra": true,
                          "result": [
                            {
                              "update_id": 18,
                              "update_extra": "ignored",
                              "message": {
                                "chat": {"id": 9876543210, "type": "private", "first_name": "João"},
                                "text": "/start",
                                "date": 1796300000
                              }
                            },
                            {"update_id": 19, "edited_message": {}}
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.getUpdates(17, 25)).containsExactly(
                new TelegramUpdate(18, new TelegramUpdate.Message(
                        new TelegramUpdate.Chat(9876543210L, "private"), "/start")),
                new TelegramUpdate(19, null));
        server.verify();
    }
}
