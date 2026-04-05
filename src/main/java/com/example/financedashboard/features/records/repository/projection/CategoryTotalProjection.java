package com.example.financedashboard.features.records.repository.projection;

import java.math.BigDecimal;

public interface CategoryTotalProjection {
    String getCategory();
    BigDecimal getTotalAmount();
}
