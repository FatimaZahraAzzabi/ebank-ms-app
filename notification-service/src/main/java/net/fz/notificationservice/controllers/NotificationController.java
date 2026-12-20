package net.fz.notificationservice.controllers;

import lombok.RequiredArgsConstructor;
import net.fz.notificationservice.entities.Notification;
import net.fz.notificationservice.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    /** Le client ne voit que ses notifications (identite = sub du jeton). */
    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<Notification> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.findForCustomer(jwt.getSubject());
    }

    @PostMapping("/{id}/read")
    @PreAuthorize("hasRole('CLIENT')")
    public Notification markAsRead(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.markAsRead(id, jwt.getSubject());
    }
}
