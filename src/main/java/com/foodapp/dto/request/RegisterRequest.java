package com.foodapp.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RegisterRequest {

    @NotBlank
    private String username;

    @NotBlank
    private String password;

    private String dietaryPreference; // name, e.g. "VEGETARIAN"; optional

    private BigDecimal weeklyBudget;

    private Integer householdSize;
}
