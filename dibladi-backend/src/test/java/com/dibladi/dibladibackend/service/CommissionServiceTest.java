package com.dibladi.dibladibackend.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommissionServiceTest {
    private final CommissionService commissionService = new CommissionService(new BigDecimal("0.08"));

    @Test
    void calculatesEightPercentAndVendorAmountFromOneCommissionValue() {
        assertBreakdown("1000.00", "80.00", "920.00");
        assertBreakdown("33.33", "2.67", "30.66");
    }

    private void assertBreakdown(String base, String expectedCommission, String expectedVendor) {
        BigDecimal baseAmount = new BigDecimal(base);
        CommissionService.CommissionBreakdown breakdown = commissionService.calculate(baseAmount);

        assertEquals(new BigDecimal(expectedCommission), breakdown.commissionAmount());
        assertEquals(new BigDecimal(expectedVendor), breakdown.vendorAmount());
        assertEquals(baseAmount.setScale(2, RoundingMode.HALF_UP),
                breakdown.commissionAmount().add(breakdown.vendorAmount()));
    }
}
