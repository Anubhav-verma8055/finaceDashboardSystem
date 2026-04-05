package com.example.financedashboard.features.records.repository.projection;

import java.math.BigDecimal;

public interface SummaryProjection {
    BigDecimal getTotalIncome();
    BigDecimal getTotalExpense();
}
