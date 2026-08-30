package com.foodapp.service.ai;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class PriceImpactContext {
    private String ingredientName;
    private String store;
    private BigDecimal oldPrice;
    private BigDecimal newPrice;
    private BigDecimal percentChange;
    private boolean promotion;
    private boolean usedInUpcomingPlan;
    private BigDecimal quantityNeeded;
    private String unit;
    private BigDecimal dollarImpact;
    private BigDecimal impactScore;
    private boolean tightBudget;
}
