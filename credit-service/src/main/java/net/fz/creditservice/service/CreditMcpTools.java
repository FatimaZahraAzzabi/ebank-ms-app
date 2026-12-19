package net.fz.creditservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.fz.creditservice.dto.CreditRequestDto;
import net.fz.creditservice.entities.Channel;
import net.fz.creditservice.entities.CreditRequest;
import net.fz.creditservice.entities.TelegramLink;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Outils MCP appeles par le chatbot Telegram. L'endpoint /mcp est reserve au role BOT
 * (compte de service du bot). L'identite du client n'est JAMAIS deduite du texte du LLM :
 * le bot fournit le chatId reel recu de Telegram, et le service retrouve le client verifie
 * grace a l'association creee depuis Angular.
 *
 * Les erreurs metier sont renvoyees dans le resultat (success=false + errorCode) afin que
 * le bot affiche un message clair au client.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreditMcpTools {

    public record ToolResult(boolean success, String errorCode, String message,
                             CreditRequestDto request, List<CreditRequestDto> requests) {

        static ToolResult error(String code, String message) {
            return new ToolResult(false, code, message, null, null);
        }
    }

    private final TelegramLinkService linkService;
    private final CreditService creditService;

    @McpTool(name = "link_telegram_account",
            description = "Associe un chat Telegram a l'identite E-Bank du client a partir du code a usage unique "
                    + "genere dans son espace Angular. Appele par le bot, jamais par le LLM.")
    public ToolResult linkTelegramAccount(
            @McpToolParam(description = "Identifiant du chat Telegram fourni par le bot") long chatId,
            @McpToolParam(description = "Code a usage unique affiche dans l'espace E-Bank") String code) {
        try {
            TelegramLink link = linkService.link(chatId, code);
            return new ToolResult(true, null, "Compte associe a " + link.getCustomerUsername(), null, null);
        } catch (IllegalArgumentException e) {
            return ToolResult.error("INVALID_CODE", e.getMessage());
        }
    }

    @McpTool(name = "submit_credit_request",
            description = "Enregistre une demande de credit pour le client associe au chat Telegram. "
                    + "A appeler UNIQUEMENT apres confirmation explicite du client. Retourne la reference.")
    public ToolResult submitCreditRequest(
            @McpToolParam(description = "Identifiant du chat Telegram fourni par le bot") long chatId,
            @McpToolParam(description = "Montant du credit (entre 1000 et 1000000)") double amount,
            @McpToolParam(description = "Duree du credit en mois (entre 6 et 360)") int durationMonths) {
        Optional<TelegramLink> link = linkService.find(chatId);
        if (link.isEmpty()) {
            return ToolResult.error("NOT_LINKED", "Ce compte Telegram n'est pas associe a un client E-Bank");
        }
        if (amount < 1000 || amount > 1_000_000) {
            return ToolResult.error("INVALID_AMOUNT", "Le montant doit etre compris entre 1 000 et 1 000 000");
        }
        if (durationMonths < 6 || durationMonths > 360) {
            return ToolResult.error("INVALID_DURATION", "La duree doit etre comprise entre 6 et 360 mois");
        }
        CreditRequest created = creditService.create(link.get().getCustomerSub(),
                link.get().getCustomerUsername(), BigDecimal.valueOf(amount), durationMonths, Channel.TELEGRAM);
        log.info("Demande {} deposee via Telegram (chatId={})", created.getReference(), chatId);
        return new ToolResult(true, null, "Demande enregistree", CreditRequestDto.from(created), null);
    }

    @McpTool(name = "get_my_credit_requests",
            description = "Retourne le statut des demandes de credit du client associe au chat Telegram "
                    + "(uniquement les siennes, tous canaux confondus).")
    public ToolResult getMyCreditRequests(
            @McpToolParam(description = "Identifiant du chat Telegram fourni par le bot") long chatId) {
        Optional<TelegramLink> link = linkService.find(chatId);
        if (link.isEmpty()) {
            return ToolResult.error("NOT_LINKED", "Ce compte Telegram n'est pas associe a un client E-Bank");
        }
        List<CreditRequestDto> requests = creditService.findByCustomer(link.get().getCustomerSub())
                .stream().map(CreditRequestDto::from).toList();
        return new ToolResult(true, null, requests.size() + " demande(s)", null, requests);
    }
}
