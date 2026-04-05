package com.example.financedashboard.features.records.repository.projection;

import java.math.BigDecimal;

public interface MonthlyTrendProjection {
   /* Integer getYear();
    Integer getMonth();*/
    BigDecimal getIncome();
    BigDecimal getExpense();

    String getReportYear();

    Object getReportMonth();
}
