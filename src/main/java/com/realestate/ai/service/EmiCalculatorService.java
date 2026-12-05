package com.realestate.ai.service;

import com.realestate.ai.dto.EmiCalculationResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class EmiCalculatorService {

    public EmiCalculationResponse calculateEmi(
            BigDecimal propertyPrice,
            BigDecimal downPaymentPercentage,
            BigDecimal annualInterestRate,
            int tenureYears) {

        // 1. Validate inputs
        if (propertyPrice == null
                || propertyPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Property price must be greater than zero."
            );
        }

        if (downPaymentPercentage == null
                || downPaymentPercentage.compareTo(BigDecimal.ZERO) < 0
                || downPaymentPercentage.compareTo(
                new BigDecimal("100")) >= 0) {
            throw new IllegalArgumentException(
                    "Down payment must be between 0 and 100 percent."
            );
        }

        if (annualInterestRate == null
                || annualInterestRate.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Interest rate cannot be negative."
            );
        }

        if (tenureYears <= 0 || tenureYears > 40) {
            throw new IllegalArgumentException(
                    "Loan tenure must be between 1 and 40 years."
            );
        }

        // 2. Calculate down payment
        BigDecimal downPayment = propertyPrice
                .multiply(downPaymentPercentage)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        // 3. Calculate loan amount
        BigDecimal loanAmount = propertyPrice.subtract(downPayment);

        // 4. Convert annual interest into monthly interest
        double monthlyRate = annualInterestRate
                .doubleValue() / 12 / 100;

        // 5. Calculate total number of monthly instalments
        int months = tenureYears * 12;

        // 6. Calculate EMI
        double principal = loanAmount.doubleValue();

        double emi;

        if (monthlyRate == 0) {

            emi = principal / months;

        } else {

            double power = Math.pow(1 + monthlyRate, months);

            emi = principal * monthlyRate * power
                    / (power - 1);
        }

        // 7. Calculate total payment and interest
        BigDecimal monthlyEmi = BigDecimal.valueOf(emi)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalPayment = monthlyEmi
                .multiply(BigDecimal.valueOf(months))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalInterest = totalPayment
                .subtract(loanAmount)
                .setScale(2, RoundingMode.HALF_UP);

        // 8. Return complete calculation
        return new EmiCalculationResponse(
                propertyPrice,
                downPayment,
                loanAmount,
                monthlyEmi,
                totalPayment,
                totalInterest,
                months
        );
    }
}

