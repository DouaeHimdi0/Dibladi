package com.dibladi.dibladibackend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class CommissionService {
    private static final int MONEY_SCALE = 2;
    private static final int RATE_SCALE = 4;

    private final BigDecimal commissionRate;

    public CommissionService(@Value("${app.commission-rate:0.08}") BigDecimal commissionRate) {
        this.commissionRate = commissionRate.setScale(RATE_SCALE, RoundingMode.HALF_UP);
    }

    public CommissionBreakdown calculate(BigDecimal baseAmount) {
        BigDecimal base = baseAmount.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal commissionAmount = base.multiply(commissionRate).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal vendorAmount = base.subtract(commissionAmount).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        return new CommissionBreakdown(commissionRate, commissionAmount, vendorAmount);
    }

    public BigDecimal getRate() {
        return commissionRate;
    }

    public record CommissionBreakdown(BigDecimal rate, BigDecimal commissionAmount, BigDecimal vendorAmount) {}
}
