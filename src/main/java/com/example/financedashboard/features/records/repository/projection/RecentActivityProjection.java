package com.example.financedashboard.features.records.repository.projection;

import com.example.financedashboard.common.model.FinancialRecordType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public interface RecentActivityProjection {
    byte[] getId();
    FinancialRecordType getType();
    BigDecimal getAmount();
    String getCategory();
    LocalDate getTransactionDate();
    String getNotes();
    Instant getCreatedAt();
}
