package com.rental_demo.appliance_rental_platform.config;

import com.rental_demo.appliance_rental_platform.model.enums.BudgetCategory;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BudgetTierConfig {
    private BudgetCategory category;
    private BigDecimal minimumMonthlyBudget;
    private BigDecimal maximumMonthlyBudget;
    private Boolean isActive = true;
}