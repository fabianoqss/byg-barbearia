package br.com.byg.barbershop.notification.controllers;

import br.com.byg.barbershop.notification.dto.request.ChannelLinkRequestDTO;
import br.com.byg.barbershop.notification.services.ChannelLinkService;
import br.com.byg.barbershop.security.principal.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/notification-channels")
public class NotificationChannelController {

    private final ChannelLinkService channelLinkService;

    @PostMapping("/telegram")
    public ResponseEntity<Void> linkTelegram(
            @AuthenticationPrincipal(errorOnInvalidType = true) AuthenticatedUser user,
            @Valid @RequestBody ChannelLinkRequestDTO channelLinkRequestDTO) {
        channelLinkService.link(user.getRole(), user.getId(), user.getName(), channelLinkRequestDTO.token());
        return ResponseEntity.noContent().build();
    }
}
