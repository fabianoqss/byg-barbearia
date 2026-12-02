package br.com.byg.barbershop.notification.adapters.logging;

import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.ports.MessageSender;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LoggingMessageSender implements MessageSender {

    @Override
    public Channel channel() {
        return Channel.TELEGRAM;
    }

    @Override
    public void send(String address, String text) {
        log.info("Telegram disabled; message of {} characters not delivered", text.length());
    }
}
