package com.foodapp.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.client.RestClient;

import java.math.RoundingMode;

/**
 * Optional LLM-backed explanation generator. Selected by AiConfig only when
 * app.ai.openai-api-key is non-blank, so the MVP is fully functional without it and this
 * is a pure enhancement rather than a hard dependency. Falls back to the rule-based
 * generator automatically if the API call fails for any reason.
 */
public class OpenAiExplanationGenerator implements ExplanationGenerator {

    private final RestClient restClient;
    private final String model;
    private final ObjectMapper mapper = new ObjectMapper();
    private final RuleBasedExplanationGenerator fallback = new RuleBasedExplanationGenerator();

    public OpenAiExplanationGenerator(String apiKey, String model) {
        this.model = model;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.openai.com/v1")
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public String explainPriceImpact(PriceImpactContext c) {
        String prompt = String.format(
                "One short sentence for a budgeting app user. Ingredient %s at %s changed %.1f%% (%s -> %s). " +
                "Used in their upcoming plan: %s. Quantity needed: %s %s. Dollar impact: $%s. Tight budget: %s. " +
                "Say plainly whether this matters and what to do, no fluff.",
                c.getIngredientName(), c.getStore(), c.getPercentChange(), c.getOldPrice(), c.getNewPrice(),
                c.isUsedInUpcomingPlan(), c.getQuantityNeeded(), c.getUnit(),
                c.getDollarImpact().setScale(2, RoundingMode.HALF_UP), c.isTightBudget()
        );
        return callOrFallback(prompt, () -> fallback.explainPriceImpact(c));
    }

    @Override
    public String explainMealPlan(MealPlanContext c) {
        String prompt = String.format(
                "One or two short sentences for a budgeting app user summarising a generated weekly meal plan: " +
                "%d meals, $%s of a $%s budget, diet: %s, promotions used: %s, meals left out: %s.",
                c.getSelectedMealNames().size(), c.getTotalCost(), c.getBudget(), c.getDietaryPreference(),
                c.getPromotionIngredientsUsed(), c.getSwappedOutMealNames()
        );
        return callOrFallback(prompt, () -> fallback.explainMealPlan(c));
    }

    private String callOrFallback(String prompt, java.util.function.Supplier<String> fallbackSupplier) {
        try {
            var requestBody = java.util.Map.of(
                    "model", model,
                    "messages", java.util.List.of(java.util.Map.of("role", "user", "content", prompt))
            );
            String body = mapper.writeValueAsString(requestBody);
            String response = restClient.post()
                    .uri("/chat/completions")
                    .body(body)
                    .retrieve()
                    .body(String.class);
            JsonNode root = mapper.readTree(response);
            return root.at("/choices/0/message/content").asText().trim();
        } catch (Exception e) {
            // Any failure (network, quota, bad key) - degrade gracefully to the deterministic explanation.
            return fallbackSupplier.get();
        }
    }
}
