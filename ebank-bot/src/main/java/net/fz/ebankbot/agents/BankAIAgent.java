
package net.fz.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class BankAIAgent {

    /**
     * Outils MCP d'ecriture/identite que le LLM ne doit JAMAIS appeler : ils sont pilotes par le code
     * du bot (confirmation explicite + chatId reel de Telegram).
     */
    private static final List<String> HIDDEN_FROM_LLM =
            List.of("submit_credit_request", "link_telegram_account", "get_my_credit_requests");

    private final ChatClient chatClient;
    private final CreditTrackingTools trackingTools;

    public BankAIAgent(
            ChatClient.Builder chatClient,
            ChatMemory chatMemory,
            ToolCallbackProvider tools,
            CreditTrackingTools trackingTools) {
        this.trackingTools = trackingTools;

        ToolCallback[] llmTools = Arrays.stream(tools.getToolCallbacks())
                .filter(t -> HIDDEN_FROM_LLM.stream().noneMatch(h -> t.getToolDefinition().name().contains(h)))
                .toArray(ToolCallback[]::new);

        this.chatClient = chatClient
                .defaultSystem("""
                         Tu es un assistant bancaire aimable et professionnel.
                        
                                                                               Règles :
                                                                               - Pour une salutation comme "Bonjour", réponds simplement par une salutation.
                                                                               - Pour une question générale, réponds directement sans appeler d'outil.
                                                                               - N'appelle aucun outil pour une simple salutation.
                                                                               - Utilise getAllCustomers uniquement si l'utilisateur demande la liste des clients.
                                                                               - Utilise findCustomerById uniquement si l'utilisateur demande les informations
                                                                                 d'un client précis et fournit son identifiant.
                                                                               - N'invente jamais les informations des clients.
                                                                               - Tu ne déposes JAMAIS de demande de crédit toi-même : si le client veut
                                                                                 emprunter, invite-le à taper /credit (le bot gère la confirmation).
                                                                               - Si le client demande le statut ou le suivi de ses demandes de crédit,
                                                                                 appelle getMyCreditRequestStatus (sans paramètre) et reprends sa réponse.
            """)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .defaultToolCallbacks(llmTools)
                .build();
    }

    public String chat(String query, String conversationId) {
        return chat(query, conversationId, null);
    }

    /** telegramChatId : identifiant reel du chat Telegram (null pour REST / Discord). */
    public String chat(String query, String conversationId, Long telegramChatId) {
        ChatClient.ChatClientRequestSpec spec = chatClient.prompt()
                .user(query)
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID, conversationId
                ));
        if (telegramChatId != null) {
            // Le chatId reel est transmis hors du texte : le LLM ne peut pas le modifier
            spec = spec.tools(trackingTools).toolContext(Map.of("chatId", telegramChatId));
        }
        return spec.call().content();
    }
}
