package net.fz.creditservice.service;

import lombok.RequiredArgsConstructor;
import net.fz.creditservice.entities.Channel;
import net.fz.creditservice.entities.CreditRequest;
import net.fz.creditservice.entities.CreditStatus;
import net.fz.creditservice.repositories.CreditRequestRepository;
import net.fz.creditservice.events.CreditEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/**
 * Regles metier des demandes de credit. Ce service est commun aux deux canaux
 * (Angular et Telegram/MCP) : la validation et le rattachement a l'identite
 * du client sont donc faits au meme endroit.
 */
@Service
@RequiredArgsConstructor
public class CreditService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CreditRequestRepository repository;
    private final ApplicationEventPublisher events;

    @Transactional
    public CreditRequest create(String customerSub, String customerUsername,
                                BigDecimal amount, int durationMonths, Channel channel) {
        CreditRequest request = CreditRequest.builder()
                .reference(newReference())
                .customerSub(customerSub)
                .customerUsername(customerUsername)
                .amount(amount)
                .durationMonths(durationMonths)
                .status(CreditStatus.PENDING)
                .channel(channel)
                .createdAt(Instant.now())
                .createdEventId(UUID.randomUUID().toString())
                .build();
        CreditRequest saved = repository.save(request);
        // Publie sur Kafka apres le commit (voir CreditEventPublisher)
        events.publishEvent(CreditEvent.created(saved));
        return saved;
    }

    @Transactional
    public CreditRequest decide(String reference, CreditStatus decision, String reason, String advisorUsername) {
        if (decision == null || decision == CreditStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La decision doit etre ACCEPTED ou REFUSED");
        }
        CreditRequest request = getByReference(reference);
        if (request.getStatus() != CreditStatus.PENDING) {
            // Une demande traitee conserve sa decision
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette demande a deja ete traitee");
        }
        request.setStatus(decision);
        request.setDecisionReason(reason);
        request.setDecidedBy(advisorUsername);
        request.setDecidedAt(Instant.now());
        request.setDecisionEventId(UUID.randomUUID().toString());
        CreditRequest saved = repository.save(request);
        events.publishEvent(CreditEvent.decided(saved));
        return saved;
    }

    @Transactional(readOnly = true)
    public CreditRequest getByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable : " + reference));
    }

    /** Un client ne peut lire que ses propres demandes ; un conseiller peut tout lire. */
    @Transactional(readOnly = true)
    public CreditRequest getForUser(String reference, String userSub, boolean advisor) {
        CreditRequest request = getByReference(reference);
        if (!advisor && !request.getCustomerSub().equals(userSub)) {
            throw new AccessDeniedException("Cette demande ne vous appartient pas");
        }
        return request;
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findByCustomer(String customerSub) {
        return repository.findByCustomerSubOrderByCreatedAtDesc(customerSub);
    }

    /** Recherche conseiller : periode de depot (bornes incluses, en UTC) et statut optionnels. */
    @Transactional(readOnly = true)
    public List<CreditRequest> search(CreditStatus status, LocalDate from, LocalDate to) {
        return repository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(startOf(from), endOf(to))
                .stream()
                .filter(c -> status == null || c.getStatus() == status)
                .toList();
    }

    static Instant startOf(LocalDate from) {
        return from == null ? Instant.EPOCH : from.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    static Instant endOf(LocalDate to) {
        return to == null ? Instant.parse("9999-01-01T00:00:00Z")
                : to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private String newReference() {
        StringBuilder sb = new StringBuilder("CR-");
        for (int i = 0; i < 8; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
