package br.com.byg.barbershop.notification.adapters.telegram;

import br.com.byg.barbershop.notification.enums.Channel;
import br.com.byg.barbershop.notification.ports.MessageSender;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TelegramMessageSender implements MessageSender {

    private final TelegramClient telegramClient;

    @Override
    public Channel channel() {
        return Channel.TELEGRAM;
    }

    @Override
    public void send(String address, String text) {
        telegramClient.sendMessage(address, text);
    }
}
