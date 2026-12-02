package br.com.byg.barbershop.notification.services;

import br.com.byg.barbershop.notification.repositories.OutboxMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class OutboxDispatcher {

    private static final int BATCH_SIZE = 50;

    private final OutboxMessageRepository outboxMessageRepository;
    private final OutboxDelivery outboxDelivery;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${byg.notification.dispatch-interval}")
    public void dispatchDueMessages() {
        outboxMessageRepository.findDueIds(Instant.now(clock), PageRequest.ofSize(BATCH_SIZE))
                .forEach(outboxDelivery::deliver);
    }
}
