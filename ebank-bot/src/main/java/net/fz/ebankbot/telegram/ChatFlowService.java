package net.fz.ebankbot.telegram;

import lombok.extern.slf4j.Slf4j;
import net.fz.ebankbot.agents.CreditTrackingTools;
import net.fz.ebankbot.mcp.CreditMcpGateway;
import net.fz.ebankbot.mcp.CreditResult;
import net.fz.ebankbot.mcp.CreditServiceUnavailableException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Logique de conversation Telegram.
 *
 * Le depot d'une demande de credit est un flux DETERMINISTE (machine a etats) et non une decision
 * du LLM : montant -> duree -> recapitulatif -> confirmation explicite (OUI) -> appel de l'outil MCP.
 * Tant que le client n'a pas confirme, aucun appel d'ecriture n'est fait : un echange interrompu
 * (ou expire) ne cree aucune demande. Les autres messages sont confies a l'agent IA.
 */
@Slf4j
@Service
public class ChatFlowService {

    private static final Duration DRAFT_TTL = Duration.ofMinutes(10);
    private static final Set<String> YES = Set.of("oui", "o", "yes", "y", "ok", "confirmer", "je confirme");
    private static final Set<String> NO = Set.of("non", "n", "no", "annuler", "cancel");

    private enum Step { AMOUNT, DURATION, CONFIRMATION }

    private record Draft(Step step, Double amount, Integer months, Instant expiresAt) {
        Draft with(Step s, Double a, Integer m) {
            return new Draft(s, a, m, Instant.now().plus(DRAFT_TTL));
        }
    }

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final CreditMcpGateway credit;
    private final BankAIAgent agent;

    public ChatFlowService(CreditMcpGateway credit, BankAIAgent agent) {
        this.credit = credit;
        this.agent = agent;
    }

    public String handle(long chatId, String text) {
        String message = text == null ? "" : text.trim();
        String lower = message.toLowerCase();

        if (lower.startsWith("/start") || lower.startsWith("/help")) {
            return help();
        }
        if (lower.startsWith("/annuler") || lower.startsWith("/cancel")) {
            return drafts.remove(chatId) != null ? "Demande annulee. Aucune demande n'a ete creee." : "Rien a annuler.";
        }
        if (lower.startsWith("/link")) {
            drafts.remove(chatId);
            return link(chatId, message);
        }
        if (lower.startsWith("/mes_demandes") || lower.startsWith("/statut")) {
            return CreditTrackingTools.format(chatId, credit);
        }
        if (lower.startsWith("/credit")) {
            return startCreditFlow(chatId);
        }

        Draft draft = activeDraft(chatId);
        if (draft != null) {
            return continueCreditFlow(chatId, draft, message);
        }
        return agent.chat(message, "tg-" + chatId, chatId);
    }

    // ---------------------------------------------------------------- association du compte

    private String link(long chatId, String message) {
        String[] parts = message.split("\\s+");
        if (parts.length < 2) {
            return "Usage : /link CODE\nGenerez le code dans E-Bank (menu Telegram) apres connexion.";
        }
        return guarded(() -> {
            CreditResult result = credit.linkAccount(chatId, parts[1]);
            return result.success()
                    ? "Compte Telegram associe a votre identite E-Bank. Tapez /credit pour deposer une demande."
                    : "Association impossible : " + result.message();
        });
    }

    // ---------------------------------------------------------------- depot d'une demande

    private String startCreditFlow(long chatId) {
        return guarded(() -> {
            // Verifie l'association avant de poser des questions au client
            CreditResult check = credit.myCreditRequests(chatId);
            if (!check.success() && "NOT_LINKED".equals(check.errorCode())) {
                return notLinkedMessage();
            }
            drafts.put(chatId, new Draft(Step.AMOUNT, null, null, Instant.now().plus(DRAFT_TTL)));
            return "Nouvelle demande de credit.\nQuel montant souhaitez-vous emprunter (en MAD, entre 1 000 et 1 000 000) ?\n"
                    + "(/annuler pour arreter)";
        });
    }

    private String continueCreditFlow(long chatId, Draft draft, String message) {
        switch (draft.step()) {
            case AMOUNT -> {
                Double amount = parseNumber(message);
                if (amount == null || amount < 1000 || amount > 1_000_000) {
                    return "Montant invalide. Indiquez un montant entre 1 000 et 1 000 000 MAD.";
                }
                drafts.put(chatId, draft.with(Step.DURATION, amount, null));
                return "Sur combien de mois (entre 6 et 360) ?";
            }
            case DURATION -> {
                Double months = parseNumber(message);
                if (months == null || months < 6 || months > 360 || months % 1 != 0) {
                    return "Duree invalide. Indiquez un nombre de mois entre 6 et 360.";
                }
                drafts.put(chatId, draft.with(Step.CONFIRMATION, draft.amount(), months.intValue()));
                return String.format("Recapitulatif de votre demande :%n- Montant : %,.0f MAD%n- Duree : %d mois%n%n"
                                + "Confirmez-vous le depot ? Repondez OUI pour confirmer ou NON pour annuler.",
                        draft.amount(), months.intValue());
            }
            default -> {
                String answer = message.toLowerCase();
                if (YES.contains(answer)) {
                    // remove() est atomique : un seul "OUI" peut declencher l'envoi
                    Draft confirmed = drafts.remove(chatId);
                    return confirmed == null ? "Aucune demande en cours. Tapez /credit." : submit(chatId, confirmed);
                }
                if (NO.contains(answer)) {
                    drafts.remove(chatId);
                    return "Demande annulee. Aucune demande n'a ete creee.";
                }
                return "Repondez OUI pour confirmer le depot ou NON pour annuler.";
            }
        }
    }

    private String submit(long chatId, Draft confirmed) {
        return guarded(() -> {
            CreditResult result = credit.submitCreditRequest(chatId, confirmed.amount(), confirmed.months());
            if (result.success()) {
                return "Votre demande est enregistree.\nReference : " + result.request().reference()
                        + "\nStatut : En attente de decision du conseiller.";
            }
            if ("NOT_LINKED".equals(result.errorCode())) {
                return notLinkedMessage();
            }
            return "La demande n'a pas pu etre enregistree : " + result.message();
        });
    }

    // ---------------------------------------------------------------- utilitaires

    private Draft activeDraft(long chatId) {
        Draft draft = drafts.get(chatId);
        if (draft != null && draft.expiresAt().isBefore(Instant.now())) {
            drafts.remove(chatId); // echange abandonne : rien n'a ete cree
            return null;
        }
        return draft;
    }

    /** Message presente au client si le microservice est injoignable. */
    private String guarded(java.util.function.Supplier<String> action) {
        try {
            return action.get();
        } catch (CreditServiceUnavailableException e) {
            log.error("Service de credit indisponible : {}", e.getMessage());
            return "Le service de demandes de credit est momentanement indisponible. "
                    + "Votre demande n'a PAS ete enregistree, veuillez reessayer dans quelques minutes.";
        }
    }

    private static Double parseNumber(String text) {
        try {
            return Double.parseDouble(text.replaceAll("[\\s\\u00A0_]", "").replace(',', '.')
                    .replaceAll("(?i)(mad|dh|dhs|mois)$", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String notLinkedMessage() {
        return "Votre compte Telegram n'est pas encore associe a E-Bank.\n"
                + "Connectez-vous a l'application E-Bank, ouvrez la page Telegram pour obtenir un code, "
                + "puis envoyez ici : /link VOTRE_CODE";
    }

    private static String help() {
        return "Bienvenue sur E-Bank.\n"
                + "/link CODE : associer ce chat a votre compte E-Bank\n"
                + "/credit : deposer une demande de credit\n"
                + "/mes_demandes : consulter le statut de mes demandes\n"
                + "/annuler : annuler la demande en cours\n"
                + "Vous pouvez aussi me poser vos questions bancaires.";
    }
}
