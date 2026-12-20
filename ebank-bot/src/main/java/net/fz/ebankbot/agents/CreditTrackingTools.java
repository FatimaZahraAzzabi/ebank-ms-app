package net.fz.ebankbot.agents;

import net.fz.ebankbot.mcp.CreditMcpGateway;
import net.fz.ebankbot.mcp.CreditResult;
import net.fz.ebankbot.mcp.CreditServiceUnavailableException;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * Extension "Suivi des demandes via Telegram".
 *
 * Outil visible du LLM SANS parametre d'identite : le chatId vient du ToolContext rempli par le
 * code du bot (chat Telegram reel). Le LLM ne peut donc consulter que les demandes du client
 * associe a la conversation ; l'outil MCP get_my_credit_requests fait le reste cote serveur.
 */
@Component
public class CreditTrackingTools {

    private final CreditMcpGateway credit;

    public CreditTrackingTools(CreditMcpGateway credit) {
        this.credit = credit;
    }

    @Tool(description = "Donne le statut des demandes de credit du client connecte a cette conversation Telegram. "
            + "A utiliser quand le client demande l'etat, le statut ou le suivi de ses demandes de credit.")
    public String getMyCreditRequestStatus(ToolContext toolContext) {
        Object chatId = toolContext.getContext().get("chatId");
        if (!(chatId instanceof Number number)) {
            return "Le suivi des demandes est disponible uniquement depuis Telegram.";
        }
        return CreditTrackingTools.format(number.longValue(), credit);
    }

    public static String format(long chatId, CreditMcpGateway credit) {
        try {
            CreditResult result = credit.myCreditRequests(chatId);
            if (!result.success()) {
                return "NOT_LINKED".equals(result.errorCode())
                        ? "Votre compte Telegram n'est pas associe a E-Bank. Utilisez /link CODE (code genere dans E-Bank)."
                        : "Consultation impossible : " + result.message();
            }
            if (result.requests().isEmpty()) {
                return "Vous n'avez aucune demande de credit pour le moment.";
            }
            return result.requests().stream()
                    .map(r -> "- " + r.reference() + " : " + r.amount() + " MAD sur " + r.durationMonths()
                            + " mois, statut " + r.statusLabel()
                            + (r.decisionReason().isBlank() ? "" : " (motif : " + r.decisionReason() + ")"))
                    .collect(Collectors.joining("\n", "Vos demandes de credit :\n", ""));
        } catch (CreditServiceUnavailableException e) {
            return "Le service de demandes de credit est momentanement indisponible, reessayez plus tard.";
        }
    }
}
