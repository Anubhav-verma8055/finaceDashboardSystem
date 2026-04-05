package com.example.financedashboard.features.records.service;

import com.example.financedashboard.common.model.FinancialRecordType;
import com.example.financedashboard.features.records.domain.FinancialRecord;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class FinancialRecordSpecifications {

    private FinancialRecordSpecifications() {
    }

    public static Specification<FinancialRecord> notDeleted() {
        return (root, query, builder) -> builder.isFalse(root.get("deleted"));
    }

    public static Specification<FinancialRecord> byId(UUID id) {
        return (root, query, builder) -> builder.equal(root.get("id"), id);
    }

    public static Specification<FinancialRecord> fromDate(LocalDate date) {
        return (root, query, builder) -> date == null ? builder.conjunction() : builder.greaterThanOrEqualTo(root.get("transactionDate"), date);
    }

    public static Specification<FinancialRecord> toDate(LocalDate date) {
        return (root, query, builder) -> date == null ? builder.conjunction() : builder.lessThanOrEqualTo(root.get("transactionDate"), date);
    }

    public static Specification<FinancialRecord> category(String category) {
        return (root, query, builder) -> category == null || category.isBlank()
                ? builder.conjunction()
                : builder.equal(builder.lower(root.get("category")), category.trim().toLowerCase());
    }

    public static Specification<FinancialRecord> type(FinancialRecordType type) {
        return (root, query, builder) -> type == null ? builder.conjunction() : builder.equal(root.get("type"), type);
    }

    public static Specification<FinancialRecord> currencyCode(String currencyCode) {
        return (root, query, builder) -> currencyCode == null || currencyCode.isBlank()
                ? builder.conjunction()
                : builder.equal(builder.upper(root.get("currencyCode")), currencyCode.trim().toUpperCase());
    }

    public static Specification<FinancialRecord> minAmount(BigDecimal minAmount) {
        return (root, query, builder) -> minAmount == null ? builder.conjunction() : builder.greaterThanOrEqualTo(root.get("amount"), minAmount);
    }

    public static Specification<FinancialRecord> maxAmount(BigDecimal maxAmount) {
        return (root, query, builder) -> maxAmount == null ? builder.conjunction() : builder.lessThanOrEqualTo(root.get("amount"), maxAmount);
    }

    public static Specification<FinancialRecord> withFilters(LocalDate fromDate,
                                                             LocalDate toDate,
                                                             String category,
                                                             FinancialRecordType type,
                                                             String currencyCode,
                                                             BigDecimal minAmount,
                                                             BigDecimal maxAmount) {
        return Specification.where(notDeleted())
                .and(fromDate(fromDate))
                .and(toDate(toDate))
                .and(category(category))
                .and(type(type))
                .and(currencyCode(currencyCode))
                .and(minAmount(minAmount))
                .and(maxAmount(maxAmount));
    }
}
