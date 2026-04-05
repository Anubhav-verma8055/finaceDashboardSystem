package com.example.financedashboard.features.records.dto;

import com.example.financedashboard.common.model.FinancialRecordType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public class FinancialRecordRequests {

    public record CreateFinancialRecordRequest(
            @NotNull @DecimalMin(value = "0.01", inclusive = true) BigDecimal amount,
            @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "currencyCode must be a valid ISO 4217 code") String currencyCode,
            @NotNull FinancialRecordType type,
            @NotBlank @Size(max = 100) String category,
            @NotNull @PastOrPresent LocalDate transactionDate,
            @Size(max = 500) String notes
    ) { }

    public record UpdateFinancialRecordRequest(
            @NotNull @DecimalMin(value = "0.01", inclusive = true) BigDecimal amount,
            @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "currencyCode must be a valid ISO 4217 code") String currencyCode,
            @NotNull FinancialRecordType type,
            @NotBlank @Size(max = 100) String category,
            @NotNull @PastOrPresent LocalDate transactionDate,
            @Size(max = 500) String notes
    ) { }

    public record FinancialRecordResponse(
            UUID id,
            BigDecimal amount,
            String currencyCode,
            FinancialRecordType type,
            String category,
            LocalDate transactionDate,
            String notes,
            String createdByEmail,
            boolean deleted,
            String createdAt,
            String updatedAt
    ) { }

    public record FinancialRecordFilter(
            LocalDate fromDate,
            LocalDate toDate,
            String category,
            FinancialRecordType type,
            String currencyCode,
            BigDecimal minAmount,
            BigDecimal maxAmount
    ) { }

    /*Newly added
    * */
    public record MonthlySummaryResponse(
            int month,
            BigDecimal totalIncome,
            BigDecimal totalExpense
    ) {}

    public record WeeklySummaryResponse(
            int week,
            BigDecimal totalExpense
    ) {}

    public record CategorySummaryResponse(
            String category,
            BigDecimal totalAmount
    ) {}
    public record UserSpendingSummaryResponse(
            String email,
            BigDecimal totalExpense
    ) {}
}
