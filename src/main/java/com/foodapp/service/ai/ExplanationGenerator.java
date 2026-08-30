package com.foodapp.service.ai;

/**
 * Pluggable "explanation" backend. The rest of the app talks to this interface only,
 * so swapping in a real LLM (or a smarter local model) later is a one-class change.
 */
public interface ExplanationGenerator {

    /**
     * Explain why a detected price/promotion change is (or isn't) relevant to a user,
     * in one or two plain-English sentences.
     */
    String explainPriceImpact(PriceImpactContext context);

    /**
     * Summarise how/why a generated weekly meal plan was assembled.
     */
    String explainMealPlan(MealPlanContext context);
}
