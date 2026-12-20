package net.fz.notificationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** Copie cote consommateur du contrat de l'evenement publie par credit-service. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreditDecisionEvent(
        String eventId,
        String eventType,
        String reference,
        String customerSub,
        String customerUsername,
        BigDecimal amount,
        int durationMonths,
        String status,
        String decisionReason) {
}
