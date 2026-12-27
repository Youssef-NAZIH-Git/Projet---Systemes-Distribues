package ma.enset.creditservice.mcp;

import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.entities.TelegramLink;
import ma.enset.creditservice.enums.SubmissionChannel;
import ma.enset.creditservice.service.CreditRequestService;
import ma.enset.creditservice.service.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CreditMcpTools {
    private final CreditRequestService creditRequestService;
    private final TelegramLinkService telegramLinkService;

    public CreditMcpTools(
            CreditRequestService creditRequestService,
            TelegramLinkService telegramLinkService) {
        this.creditRequestService = creditRequestService;
        this.telegramLinkService = telegramLinkService;
    }

    @McpTool(description = "Link a Telegram chatId to an E-Bank client account using the 6-digit code generated in Angular")
    public String linkTelegramAccount(
            @McpToolParam(description = "The Telegram chatId provided in the system context") String telegramChatId,
            @McpToolParam(description = "The 6-digit link code from the client Angular space") String code) {
        TelegramLink link = telegramLinkService.verifyAndLink(telegramChatId, code);
        return "Telegram account successfully linked to E-Bank client " + link.getClientName() + " (" + link.getClientId() + ").";
    }

    @McpTool(description = "Submit a new credit request for a linked Telegram user. ONLY call this AFTER recapping amount and duration and receiving explicit confirmation from the user.")
    public CreditRequest submitCreditRequestFromTelegram(
            @McpToolParam(description = "The Telegram chatId provided in the system context") String telegramChatId,
            @McpToolParam(description = "Credit amount in MAD (positive number)") Double amount,
            @McpToolParam(description = "Credit duration in months (positive integer)") Integer durationMonths) {
        TelegramLink link = telegramLinkService.requireLinkedAccount(telegramChatId);
        return creditRequestService.submitRequest(
                link.getClientId(),
                link.getClientName(),
                amount,
                durationMonths,
                SubmissionChannel.TELEGRAM
        );
    }

    @McpTool(description = "List all credit requests belonging to the linked Telegram user")
    public List<CreditRequest> getMyCreditRequestsFromTelegram(
            @McpToolParam(description = "The Telegram chatId provided in the system context") String telegramChatId) {
        TelegramLink link = telegramLinkService.requireLinkedAccount(telegramChatId);
        return creditRequestService.findForClient(link.getClientId());
    }

    @McpTool(description = "Get status and details of a specific credit request by reference for the linked Telegram user")
    public CreditRequest getCreditRequestStatusFromTelegram(
            @McpToolParam(description = "The Telegram chatId provided in the system context") String telegramChatId,
            @McpToolParam(description = "The credit request reference (for example CRD-1234ABCD)") String reference) {
        TelegramLink link = telegramLinkService.requireLinkedAccount(telegramChatId);
        CreditRequest request = creditRequestService.findByReference(reference);
        if (!request.getClientId().equals(link.getClientId())) {
            throw new IllegalArgumentException("Access denied: this credit request does not belong to you");
        }
        return request;
    }
}
