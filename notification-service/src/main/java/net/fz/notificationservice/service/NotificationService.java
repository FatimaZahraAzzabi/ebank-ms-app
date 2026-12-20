package net.fz.notificationservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.fz.notificationservice.dto.CreditDecisionEvent;
import net.fz.notificationservice.entities.Notification;
import net.fz.notificationservice.repositories.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;

    /**
     * Cree la notification d'un evenement de decision, une seule fois par eventId.
     *
     * @return true si une notification a ete creee, false si l'evenement etait deja traite
     */
    @Transactional
    public boolean createIfAbsent(CreditDecisionEvent event) {
        if (repository.existsByEventId(event.eventId())) {
            log.info("Evenement deja traite, ignore : eventId={} ref={}", event.eventId(), event.reference());
            return false;
        }
        boolean accepted = "ACCEPTED".equals(event.status());
        String message = accepted
                ? "Votre demande de credit " + event.reference() + " a ete ACCEPTEE."
                : "Votre demande de credit " + event.reference() + " a ete REFUSEE.";
        if (event.decisionReason() != null && !event.decisionReason().isBlank()) {
            message += " Motif : " + event.decisionReason();
        }
        repository.save(Notification.builder()
                .eventId(event.eventId())
                .reference(event.reference())
                .customerSub(event.customerSub())
                .decision(event.status())
                .message(message)
                .createdAt(Instant.now())
                .build());
        log.info("Notification creee : ref={} eventId={}", event.reference(), event.eventId());
        return true;
    }

    @Transactional(readOnly = true)
    public List<Notification> findForCustomer(String customerSub) {
        return repository.findByCustomerSubOrderByCreatedAtDesc(customerSub);
    }

    @Transactional
    public Notification markAsRead(Long id, String customerSub) {
        Notification n = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification introuvable"));
        if (!n.getCustomerSub().equals(customerSub)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette notification ne vous appartient pas");
        }
        n.setReadByCustomer(true);
        return n;
    }
}
