package ma.enset.creditservice.dto;

public record DashboardStatsDto(
        long totalCount,
        long pendingCount,
        long acceptedCount,
        long refusedCount,
        double averageDecisionSeconds
) {
}
