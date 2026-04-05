package com.example.financedashboard.features.analytics.service;

import com.example.financedashboard.features.records.dto.FinancialRecordRequests.FinancialRecordFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class DashboardWarmupService {

    private static final Logger log = LoggerFactory.getLogger(DashboardWarmupService.class);

    private final DashboardService dashboardService;

    public DashboardWarmupService(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Async("applicationTaskExecutor")
    public void warmDefaultSummary(String currencyCode) {
        log.info("Asynchronously warming dashboard summary cache for currency={}", currencyCode);
        dashboardService.summary(currencyCode, new FinancialRecordFilter(null, null, null, null, currencyCode, null, null));
    }
}
