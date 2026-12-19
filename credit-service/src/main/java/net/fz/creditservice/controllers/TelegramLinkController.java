package net.fz.creditservice.controllers;

import lombok.RequiredArgsConstructor;
import net.fz.creditservice.entities.TelegramLinkCode;
import net.fz.creditservice.service.TelegramLinkService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/telegram")
@RequiredArgsConstructor
public class TelegramLinkController {

    public record LinkCodeResponse(String code, Instant expiresAt) {
    }

    private final TelegramLinkService linkService;

    /** CLIENT connecte dans Angular : obtient le code a envoyer au bot (/link CODE). */
    @PostMapping("/link-code")
    @PreAuthorize("hasRole('CLIENT')")
    public LinkCodeResponse linkCode(@AuthenticationPrincipal Jwt jwt) {
        TelegramLinkCode code = linkService.generateCode(jwt.getSubject(), CreditController.username(jwt));
        return new LinkCodeResponse(code.getCode(), code.getExpiresAt());
    }
}
