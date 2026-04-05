package com.example.financedashboard.features.analytics.dto;

import com.example.financedashboard.common.model.FinancialRecordType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record DashboardSummaryResponse(
        String currencyCode,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal netBalance,
        Map<String, BigDecimal> categoryWiseTotals,
        List<RecentActivityItem> recentActivity,
        List<MonthlyTrendItem> monthlyTrends
) {
    public record RecentActivityItem(
            UUID id,
            FinancialRecordType type,
            BigDecimal amount,
            String category,
            LocalDate transactionDate,
            String notes
    ) { }

    public record MonthlyTrendItem(
            String yearMonth,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal net
    ) { }
}
