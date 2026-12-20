package net.fz.creditservice.events;

import net.fz.creditservice.entities.CreditRequest;

import java.math.BigDecimal;
import java.time.Instant;


public record CreditEvent(
        String eventId,
        CreditEventType eventType,
        Instant occurredAt,
        String reference,
        String customerSub,
        String customerUsername,
        BigDecimal amount,
        int durationMonths,
        String status,
        String channel,
        String decisionReason,
        String decidedBy) {

    public static CreditEvent created(CreditRequest c) {
        return new CreditEvent(c.getCreatedEventId(), CreditEventType.CREDIT_REQUEST_CREATED, c.getCreatedAt(),
                c.getReference(), c.getCustomerSub(), c.getCustomerUsername(), c.getAmount(),
                c.getDurationMonths(), "PENDING", c.getChannel().name(), null, null);
    }

    public static CreditEvent decided(CreditRequest c) {
        return new CreditEvent(c.getDecisionEventId(), CreditEventType.CREDIT_REQUEST_DECIDED, c.getDecidedAt(),
                c.getReference(), c.getCustomerSub(), c.getCustomerUsername(), c.getAmount(),
                c.getDurationMonths(), c.getStatus().name(), c.getChannel().name(),
                c.getDecisionReason(), c.getDecidedBy());
    }
}
