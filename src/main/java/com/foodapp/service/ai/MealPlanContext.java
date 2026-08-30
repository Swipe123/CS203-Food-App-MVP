package com.foodapp.service.ai;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
public class MealPlanContext {
    private List<String> selectedMealNames;
    private BigDecimal totalCost;
    private BigDecimal budget;
    private String dietaryPreference;
    private List<String> promotionIngredientsUsed;
    private List<String> swappedOutMealNames; // meals dropped in favour of cheaper alternatives
}
