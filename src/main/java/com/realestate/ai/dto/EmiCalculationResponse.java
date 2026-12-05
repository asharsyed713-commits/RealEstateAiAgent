package com.realestate.ai.dto;

import java.math.BigDecimal;

public record EmiCalculationResponse(
        BigDecimal propertyPrice,
        BigDecimal downPayment,
        BigDecimal loanAmount,
        BigDecimal monthlyEmi,
        BigDecimal totalPayment,
        BigDecimal totalInterest,
        int tenureMonths
) {
}
