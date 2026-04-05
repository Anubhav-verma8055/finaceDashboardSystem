package com.example.financedashboard;

import com.example.financedashboard.common.model.FinancialRecordType;
import com.example.financedashboard.features.records.service.FinancialRecordSpecifications;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class SpecificationTest {
    @Test
    void specificationFactoryIsAvailable() {
        assertNotNull(FinancialRecordSpecifications.withFilters(null, null, null, FinancialRecordType.INCOME, "INR", null, null));
    }
}
