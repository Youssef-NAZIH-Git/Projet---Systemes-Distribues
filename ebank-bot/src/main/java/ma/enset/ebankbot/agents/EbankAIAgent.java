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
                + "For EVERY new credit request (even if the user confirmed a previous request earlier in the conversation): collect both amount and duration in months, display a clear recap (amount and duration), and ask for explicit confirmation. "
                + "NEVER call submitCreditRequestFromTelegram in the same turn as the initial request and NEVER reuse a previous confirmation; only call it after the user sends a fresh explicit confirmation message directly replying to your recap. "
                + "If the user replies cancel, annuler, stop, or non, do not call submitCreditRequestFromTelegram and confirm that no request was created. "
                + "Once submitted, clearly return the credit request reference. "
                + "If the user asks to track or check their credit requests or a specific reference, call getMyCreditRequestsFromTelegram or getCreditRequestStatusFromTelegram and show reference, amount, duration, status, and decision reason if available.";

        return chatClient.prompt(prompt)
                .system(telegramRules)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "telegram-" + telegramChatId))
                .call()
                .content();
    }
}
