package com.foodapp.dto.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateProfileRequest {
    private String dietaryPreference;
    private BigDecimal weeklyBudget;
    private Integer householdSize;
}
