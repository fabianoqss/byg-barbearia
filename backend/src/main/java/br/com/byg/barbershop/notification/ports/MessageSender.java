package br.com.byg.barbershop.notification.ports;

import br.com.byg.barbershop.notification.enums.Channel;

public interface MessageSender {

    Channel channel();

    void send(String address, String text);
}
