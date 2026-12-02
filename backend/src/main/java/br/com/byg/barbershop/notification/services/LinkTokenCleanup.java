package br.com.byg.barbershop.notification.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkTokenCleanup {

    private final ChannelLinkService channelLinkService;

    @Scheduled(cron = "0 17 * * * *")
    public void deleteExpiredTokens() {
        int deleted = channelLinkService.deleteExpiredTokens();
        if (deleted > 0) {
            log.info("Deleted {} expired notification link tokens", deleted);
        }
    }
}
