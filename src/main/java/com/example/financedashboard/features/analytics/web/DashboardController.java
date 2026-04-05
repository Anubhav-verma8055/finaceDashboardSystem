package com.example.financedashboard.features.analytics.web;

import com.example.financedashboard.common.model.FinancialRecordType;
import com.example.financedashboard.features.analytics.dto.DashboardSummaryResponse;
import com.example.financedashboard.features.analytics.service.DashboardService;
import com.example.financedashboard.features.records.dto.FinancialRecordRequests.FinancialRecordFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('VIEWER','ANALYST','ADMIN')")
    @Operation(summary = "Return dashboard summary metrics")
    public DashboardSummaryResponse summary(
            @RequestParam(defaultValue = "INR") String currencyCode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) FinancialRecordType type,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount) {
        return dashboardService.summary(currencyCode, new FinancialRecordFilter(fromDate, toDate, category, type, currencyCode, minAmount, maxAmount));
    }
}
