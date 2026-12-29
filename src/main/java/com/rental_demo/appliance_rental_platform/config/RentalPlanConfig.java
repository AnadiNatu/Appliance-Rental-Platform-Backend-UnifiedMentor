package com.rental_demo.appliance_rental_platform.config;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RentalPlanConfig {
    private String planName;
    private Integer durationMonths;
    private BigDecimal monthlyRent;
    private BigDecimal discountPercentage;
    private Boolean isActive = true;
    private Boolean isPopular = false;
}