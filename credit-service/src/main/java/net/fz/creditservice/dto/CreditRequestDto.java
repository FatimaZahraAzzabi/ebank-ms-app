package net.fz.creditservice.dto;

import net.fz.creditservice.entities.Channel;
import net.fz.creditservice.entities.CreditRequest;
import net.fz.creditservice.entities.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditRequestDto(
        String reference,
        String customerUsername,
        BigDecimal amount,
        int durationMonths,
        CreditStatus status,
        Channel channel,
        Instant createdAt,
        Instant decidedAt,
        String decisionReason,
        String decidedBy) {

    public static CreditRequestDto from(CreditRequest c) {
        return new CreditRequestDto(c.getReference(), c.getCustomerUsername(), c.getAmount(),
                c.getDurationMonths(), c.getStatus(), c.getChannel(), c.getCreatedAt(),
                c.getDecidedAt(), c.getDecisionReason(), c.getDecidedBy());
    }
}
