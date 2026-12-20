package net.fz.creditservice.dto;


public record CreditStats(
        long total,
        long pending,
        long accepted,
        long refused,
        Double averageDecisionSeconds) {
}
