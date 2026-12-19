package net.fz.creditservice.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.fz.creditservice.dto.CreateCreditRequest;
import net.fz.creditservice.dto.CreditRequestDto;
import net.fz.creditservice.dto.CreditStats;
import net.fz.creditservice.dto.DecisionRequest;
import net.fz.creditservice.entities.Channel;
import net.fz.creditservice.entities.CreditRequest;
import net.fz.creditservice.entities.CreditStatus;
import net.fz.creditservice.events.CreditEvent;
import net.fz.creditservice.events.CreditEventPublisher;
import net.fz.creditservice.service.CreditService;
import net.fz.creditservice.service.CreditStatsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@RestController
@RequestMapping("/credits")
@RequiredArgsConstructor
public class CreditController {

    private final CreditService creditService;
    private final CreditStatsService statsService;
    private final CreditEventPublisher eventPublisher;

    /** CLIENT : depose une demande depuis Angular. */
    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<CreditRequestDto> create(@Valid @RequestBody CreateCreditRequest body,
                                                   @AuthenticationPrincipal Jwt jwt) {
        CreditRequest created = creditService.create(jwt.getSubject(), username(jwt),
                body.amount(), body.durationMonths(), Channel.ANGULAR);
        return ResponseEntity.status(HttpStatus.CREATED).body(CreditRequestDto.from(created));
    }

    /** CLIENT : ses propres demandes (tous canaux confondus). */
    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequestDto> myRequests(@AuthenticationPrincipal Jwt jwt) {
        return creditService.findByCustomer(jwt.getSubject()).stream().map(CreditRequestDto::from).toList();
    }

    /** ADVISOR : toutes les demandes, filtrables par statut et par periode de depot. */
    @GetMapping
    @PreAuthorize("hasRole('ADVISOR')")
    public List<CreditRequestDto> search(
            @RequestParam(required = false) CreditStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.search(status, from, to).stream().map(CreditRequestDto::from).toList();
    }

    /** ADVISOR : tableau de bord (en attente / acceptees / refusees + delai moyen de decision). */
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADVISOR')")
    public CreditStats stats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return statsService.compute(from, to);
    }

    /** CLIENT proprietaire ou ADVISOR. Un autre client recoit 403. */
    @GetMapping("/{reference}")
    @PreAuthorize("hasAnyRole('CLIENT','ADVISOR')")
    public CreditRequestDto get(@PathVariable String reference,
                                @AuthenticationPrincipal Jwt jwt,
                                Authentication authentication) {
        boolean advisor = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADVISOR"));
        return CreditRequestDto.from(creditService.getForUser(reference, jwt.getSubject(), advisor));
    }

    /** ADVISOR : accepte ou refuse une demande, avec un motif obligatoire. */
    @PostMapping("/{reference}/decision")
    @PreAuthorize("hasRole('ADVISOR')")
    public CreditRequestDto decide(@PathVariable String reference,
                                   @Valid @RequestBody DecisionRequest body,
                                   @AuthenticationPrincipal Jwt jwt) {
        return CreditRequestDto.from(
                creditService.decide(reference, body.decision(), body.reason(), username(jwt)));
    }

    /**
     * ADVISOR : republie l'evenement de decision avec le MEME eventId (demonstration de
     * l'idempotence du consommateur de notifications). Equivalent d'un rejeu Kafka.
     */
    @PostMapping("/{reference}/events/replay")
    @PreAuthorize("hasRole('ADVISOR')")
    public ResponseEntity<Void> replayDecisionEvent(@PathVariable String reference) {
        CreditRequest request = creditService.getByReference(reference);
        if (request.getStatus() == CreditStatus.PENDING) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        eventPublisher.publish(CreditEvent.decided(request));
        return ResponseEntity.accepted().build();
    }

    static String username(Jwt jwt) {
        String name = jwt.getClaimAsString("preferred_username");
        return name != null ? name : jwt.getSubject();
    }
}
