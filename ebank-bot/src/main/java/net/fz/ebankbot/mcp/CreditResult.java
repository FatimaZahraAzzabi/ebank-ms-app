package net.fz.ebankbot.mcp;

import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

/** Resultat d'un outil MCP de credit-service (voir CreditMcpTools.ToolResult). */
public record CreditResult(boolean success, String errorCode, String message,
                           CreditSummary request, List<CreditSummary> requests) {

    public record CreditSummary(String reference, String amount, int durationMonths,
                                String status, String channel, String createdAt, String decisionReason) {

        static CreditSummary from(JsonNode n) {
            return new CreditSummary(n.path("reference").asText(), n.path("amount").asText(),
                    n.path("durationMonths").asInt(), n.path("status").asText(), n.path("channel").asText(),
                    n.path("createdAt").asText(), n.path("decisionReason").asText(""));
        }

        public String statusLabel() {
            return switch (status) {
                case "PENDING" -> "En attente";
                case "ACCEPTED" -> "Acceptee";
                case "REFUSED" -> "Refusee";
                default -> status;
            };
        }
    }

    static CreditResult from(JsonNode json) {
        List<CreditSummary> list = new ArrayList<>();
        json.path("requests").forEach(n -> list.add(CreditSummary.from(n)));
        CreditSummary single = json.hasNonNull("request") ? CreditSummary.from(json.path("request")) : null;
        return new CreditResult(json.path("success").asBoolean(), json.path("errorCode").asText(null),
                json.path("message").asText(""), single, list);
    }
}
