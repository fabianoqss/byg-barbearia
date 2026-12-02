package br.com.byg.barbershop.notification.exceptions;

public class MessageDeliveryException extends RuntimeException {

    public MessageDeliveryException(String message) {
        super(message);
    }
}
