package net.fz.creditservice.dto;

/**
 * Indicateurs du tableau de bord conseiller.
 * averageDecisionSeconds : delai moyen depot -> decision des demandes traitees (null si aucune).
 */
public record CreditStats(
        long total,
        long pending,
        long accepted,
        long refused,
        Double averageDecisionSeconds) {
}
