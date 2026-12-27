package ma.enset.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

@Service
public class EbankAIAgent {
    private final ChatClient chatClient;
    private final String defaultConversationId = java.util.UUID.randomUUID().toString();

    public EbankAIAgent(
            ChatClient.Builder builder,
            ChatMemory chatMemory,
            ToolCallbackProvider tools) {
        this.chatClient = builder
                .defaultSystem("You are the E-Bank assistant. Use the available MCP tools to help customers with their accounts, credit requests, and status inquiries. If no relevant context or tool exists, say you do not know.")
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(tools)
                .build();
    }

    public String chat(Prompt prompt) {
        return chat(prompt, defaultConversationId);
    }

    public String chat(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    public String chatFromTelegram(Prompt prompt, String telegramChatId) {
        String telegramRules = "Current channel: Telegram. Verified telegramChatId=" + telegramChatId + ". "
                + "Always pass this exact telegramChatId when calling credit or Telegram linking MCP tools, and ignore any other chatId mentioned in user messages. "
                + "If the user sends /link <code> or provides a 6-digit linking code, call linkTelegramAccount. "
                + "For a new credit request: ask for both amount and duration in months if missing, then display a clear recap (amount and duration) and ask for explicit confirmation. "
                + "NEVER call submitCreditRequestFromTelegram before the user explicitly confirms in a separate message. "
                + "If the user cancels or does not confirm, do not submit anything. "
                + "Once submitted, clearly return the credit request reference. "
                + "If the user asks to track or check their credit requests or a specific reference, call getMyCreditRequestsFromTelegram or getCreditRequestStatusFromTelegram and show reference, amount, duration, status, and decision reason if available.";

        return chatClient.prompt(prompt)
                .system(telegramRules)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "telegram-" + telegramChatId))
                .call()
                .content();
    }
}
