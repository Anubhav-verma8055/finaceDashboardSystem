package com.example.financedashboard.features.records.web;

import com.example.financedashboard.common.model.FinancialRecordType;
import com.example.financedashboard.common.security.SecurityUtils;
import com.example.financedashboard.features.records.dto.FinancialRecordRequests.*;
import com.example.financedashboard.features.records.service.FinancialRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Slice;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/records")
@Tag(name = "Financial Records")
public class FinancialRecordController {

    private final FinancialRecordService recordService;

    public FinancialRecordController(FinancialRecordService recordService) {
        this.recordService = recordService;
    }

    //ok
    @PostMapping
    @Secured("ROLE_ADMIN")
    @Operation(summary = "Create a financial record")
    public FinancialRecordResponse create(@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                          @Valid @RequestBody CreateFinancialRecordRequest request) {
        return recordService.create(request, idempotencyKey);
    }

    //case 1 :- category , start date ,end date and the type, max amoutn , min amount
    @GetMapping
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @Operation(summary = "Search financial records")
    public Slice<FinancialRecordResponse> search(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) FinancialRecordType type,
            @RequestParam(required = false) String currencyCode,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return recordService.search(new FinancialRecordFilter(fromDate, toDate, category, type, currencyCode, minAmount, maxAmount), page, size);
    }

    //ok
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @Operation(summary = "Get a record by ID")
    public FinancialRecordResponse getById(@PathVariable UUID id) {
        return recordService.getById(id);
    }

    //update - ok
    @PutMapping("/{id}")
    @Secured("ROLE_ADMIN")
    @Operation(summary = "Update a record")
    public FinancialRecordResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateFinancialRecordRequest request) {
        return recordService.update(id, request);
    }

    //ok
    @DeleteMapping("/{id}")
    @Secured("ROLE_ADMIN")
    @Operation(summary = "Soft delete a record")
    public void delete(@PathVariable UUID id) {
        recordService.delete(id);
    }

   /*Newly added filters*/
    //User-wise Records (Filtering by creator) ;- ok
    @GetMapping("/by-user")
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @Operation(summary = "Get records by user email")
    public Slice<FinancialRecordResponse> getByUser(
            @RequestParam String email,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return recordService.getByUser(email, page, size);
    }

    //Monthly Expenditure Summary (Aggregation) :- Dashboard major - provide the start date , date of the month and the transaction type ok
    @GetMapping("/summary/monthly")
    @PreAuthorize("hasAnyRole('VIEWER','ANALYST','ADMIN')")
    @Operation(summary = "Get monthly expenditure summary")
    public List<MonthlySummaryResponse> getMonthlySummary(
            @RequestParam String currencyCode,
            @RequestParam int year) {
        return recordService.getMonthlySummary(currencyCode, year);
    }

    //Weekly Expenditure Summary - ok , provide the startdate , endpoint and transaction type
    @GetMapping("/summary/weekly")
    @PreAuthorize("hasAnyRole('VIEWER','ANALYST','ADMIN')")
    @Operation(summary = "Get weekly expenditure summary")
    public List<WeeklySummaryResponse> getWeeklySummary(
            @RequestParam String currencyCode,
            @RequestParam int year,
            @RequestParam int month) {
        return recordService.getWeeklySummary(currencyCode, year, month);
    }

    //
    @GetMapping("/summary/user")
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @Operation(summary = "Get user-wise spending summary")
    public List<UserSpendingSummaryResponse> getUserSummary(
            @RequestParam String currencyCode) {
        return recordService.getUserSummary(currencyCode);
    }

    //Current Logged-in User Records
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @Operation(summary = "Get my records")
    public Slice<FinancialRecordResponse> myRecords(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = SecurityUtils.currentEmail();
        return recordService.getByUser(email, page, size);
    }
}
