package com.example.financedashboard.features.analytics.service;

import com.example.financedashboard.common.config.CacheConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.financedashboard.common.model.FinancialRecordType;
import com.example.financedashboard.features.analytics.dto.DashboardSummaryResponse;
import com.example.financedashboard.features.records.dto.FinancialRecordRequests.FinancialRecordFilter;
import com.example.financedashboard.features.records.repository.FinancialRecordRepository;
import com.example.financedashboard.features.records.repository.projection.CategoryTotalProjection;
import com.example.financedashboard.features.records.repository.projection.MonthlyTrendProjection;
import com.example.financedashboard.features.records.repository.projection.RecentActivityProjection;
import com.example.financedashboard.features.records.repository.projection.SummaryProjection;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final FinancialRecordRepository recordRepository;

    public DashboardService(FinancialRecordRepository recordRepository) {
        this.recordRepository = recordRepository;
    }

    @PreAuthorize("hasAnyRole('VIEWER','ANALYST','ADMIN')")
    @Cacheable(cacheNames = CacheConfig.DASHBOARD_CACHE, key = "#currencyCode + ':' + #filter")
    public DashboardSummaryResponse summary(String currencyCode, FinancialRecordFilter filter) {
        log.debug("Calculating dashboard summary for currency={} filter={}", currencyCode, filter);
        SummaryProjection summary = recordRepository.aggregateSummary(currencyCode, filter.fromDate(), filter.toDate(), filter.category(), filter.type() == null ? null : filter.type().name(), filter.minAmount(), filter.maxAmount());
        BigDecimal totalIncome = normalize(summary == null || summary.getTotalIncome() == null ? BigDecimal.ZERO : summary.getTotalIncome());
        BigDecimal totalExpense = normalize(summary == null || summary.getTotalExpense() == null ? BigDecimal.ZERO : summary.getTotalExpense());
        BigDecimal netBalance = normalize(totalIncome.subtract(totalExpense));

        Map<String, BigDecimal> categoryWiseTotals = recordRepository.categoryTotals(currencyCode, filter.fromDate(), filter.toDate(), filter.category(), filter.type() == null ? null : filter.type().name(), filter.minAmount(), filter.maxAmount())
                .stream()
                .collect(Collectors.toMap(CategoryTotalProjection::getCategory,
                        p -> normalize(p.getTotalAmount()),
                        (a, b) -> a,
                        LinkedHashMap::new));

        List<DashboardSummaryResponse.RecentActivityItem> recentActivity = recordRepository.recentActivity(currencyCode, filter.fromDate(), filter.toDate(), filter.category(), filter.type() == null ? null : filter.type().name(), filter.minAmount(), filter.maxAmount())
                .stream()
                .map(p -> new DashboardSummaryResponse.RecentActivityItem(
                        mapToUUID(p.getId()),
                        p.getType(),
                        p.getAmount(),
                        p.getCategory(),
                        p.getTransactionDate(),
                        p.getNotes()))
                .toList();

        List<DashboardSummaryResponse.MonthlyTrendItem> monthlyTrends = recordRepository
                .monthlyTrends(currencyCode, filter.fromDate(), filter.toDate(), filter.category(),
                        filter.type() == null ? null : filter.type().name(),
                        filter.minAmount(), filter.maxAmount())
                .stream()
                .map(p -> {
                    BigDecimal income = normalize(p.getIncome());
                    BigDecimal expense = normalize(p.getExpense());

                    return new DashboardSummaryResponse.MonthlyTrendItem(
                            p.getReportYear() + "-" + String.format("%02d", p.getReportMonth()),
                            income,
                            expense,
                            normalize(income.subtract(expense))
                    );
                })
                .toList();

        DashboardSummaryResponse response = new DashboardSummaryResponse(currencyCode.toUpperCase(), totalIncome, totalExpense, netBalance, categoryWiseTotals, recentActivity, monthlyTrends);
        log.info("Built dashboard summary for currency={}", currencyCode.toUpperCase());
        return response;
    }

    private BigDecimal normalize(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP) : value.setScale(4, RoundingMode.HALF_UP);
    }

    private UUID mapToUUID(byte[] bytes) {
        if (bytes == null) return null;
        ByteBuffer bb = ByteBuffer.wrap(bytes);
        long high = bb.getLong();
        long low = bb.getLong();
        return new UUID(high, low);
    }
}
