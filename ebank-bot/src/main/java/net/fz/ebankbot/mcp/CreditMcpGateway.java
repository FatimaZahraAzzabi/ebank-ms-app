package net.fz.ebankbot.mcp;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

/**
 * Appelle les outils MCP de credit-service avec le chatId REEL de la conversation Telegram.
 * Le LLM n'intervient pas ici : l'identite et la confirmation sont geres par le code du bot.
 */
@Slf4j
@Component
public class CreditMcpGateway {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final List<McpSyncClient> clients;

    public CreditMcpGateway(List<McpSyncClient> clients) {
        this.clients = clients;
    }

    public CreditResult linkAccount(long chatId, String code) {
        return call("link_telegram_account", Map.of("chatId", chatId, "code", code));
    }

    public CreditResult submitCreditRequest(long chatId, double amount, int durationMonths) {
        return call("submit_credit_request",
                Map.of("chatId", chatId, "amount", amount, "durationMonths", durationMonths));
    }

    public CreditResult myCreditRequests(long chatId) {
        return call("get_my_credit_requests", Map.of("chatId", chatId));
    }

    private CreditResult call(String tool, Map<String, Object> arguments) {
        try {
            McpSyncClient client = findClientWithTool(tool);
            McpSchema.CallToolResult result = client.callTool(
                    McpSchema.CallToolRequest.builder().name(tool).arguments(arguments).build());
            String text = result.content().stream()
                    .filter(c -> c instanceof McpSchema.TextContent)
                    .map(c -> ((McpSchema.TextContent) c).text())
                    .findFirst().orElse("{}");
            if (Boolean.TRUE.equals(result.isError())) {
                log.warn("Outil MCP {} en erreur : {}", tool, text);
                return new CreditResult(false, "TOOL_ERROR", text, null, List.of());
            }
            JsonNode json = MAPPER.readTree(text);
            return CreditResult.from(json);
        } catch (CreditServiceUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("Appel MCP {} impossible : {}", tool, e.toString());
            throw new CreditServiceUnavailableException("Service de credit indisponible", e);
        }
    }

    private McpSyncClient findClientWithTool(String tool) {
        for (McpSyncClient client : clients) {
            try {
                boolean found = client.listTools().tools().stream().anyMatch(t -> t.name().equals(tool));
                if (found) {
                    return client;
                }
            } catch (Exception e) {
                log.debug("Client MCP injoignable : {}", e.getMessage());
            }
        }
        throw new CreditServiceUnavailableException("Outil MCP introuvable : " + tool, null);
    }
}
