package net.fz.ebankbot.security;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import io.modelcontextprotocol.common.McpTransportContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ajoute "Authorization: Bearer <jeton du compte de service>" a chaque requete MCP
 * du client HTTP. credit-service n'accepte /mcp que pour le role BOT.
 */
@Configuration
public class McpAuthConfig {

    @Bean
    McpSyncHttpClientRequestCustomizer mcpBearerCustomizer(ServiceTokenProvider tokens) {
        return (builder, method, endpoint, body, context) -> {
            String token = tokens.getToken();
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
        };
    }
}
