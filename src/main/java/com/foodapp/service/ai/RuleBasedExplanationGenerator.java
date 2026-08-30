package com.foodapp.service.ai;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Deterministic, offline fallback so the MVP works out of the box without any API key.
 * Selected by AiConfig whenever app.ai.openai-api-key is blank/unset.
 */
public class RuleBasedExplanationGenerator implements ExplanationGenerator {

    @Override
    public String explainPriceImpact(PriceImpactContext c) {
        String direction = c.getPercentChange().signum() >= 0 ? "increased" : "decreased";
        String pct = c.getPercentChange().abs().setScale(0, RoundingMode.HALF_UP).toPlainString();

        if (!c.isUsedInUpcomingPlan()) {
            return String.format(
                    "%s at %s %s %s%%, but it isn't in your upcoming meal plan, so this doesn't affect your budget right now.",
                    c.getIngredientName(), c.getStore(), direction, pct
            );
        }

        String impact = c.getDollarImpact().setScale(2, RoundingMode.HALF_UP).toPlainString();

        if (c.isPromotion() && c.getPercentChange().signum() < 0) {
            return String.format(
                    "%s is now on promotion at %s (%s%% cheaper). Buying it there for your planned meal saves roughly $%s this week.",
                    c.getIngredientName(), c.getStore(), pct, impact
            );
        }

        StringBuilder sb = new StringBuilder(String.format(
                "%s at %s %s %s%% and you need %s %s for your upcoming plan — about $%s difference.",
                c.getIngredientName(), c.getStore(), direction, pct,
                c.getQuantityNeeded().stripTrailingZeros().toPlainString(), c.getUnit(), impact
        ));

        if (c.getImpactScore().compareTo(BigDecimal.valueOf(2)) >= 0) {
            sb.append(c.isTightBudget()
                    ? " Since your budget is tight this week, consider swapping this meal for a cheaper alternative."
                    : " Worth keeping an eye on, though it's a manageable amount against your budget.");
        } else {
            sb.append(" This is small enough that it's not worth changing your plan.");
        }
        return sb.toString();
    }

    @Override
    public String explainMealPlan(MealPlanContext c) {
        StringBuilder sb = new StringBuilder(String.format(
                "Selected %d meals for a %s diet, totalling $%s of your $%s weekly budget.",
                c.getSelectedMealNames().size(),
                c.getDietaryPreference() != null ? c.getDietaryPreference() : "no particular",
                c.getTotalCost().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                c.getBudget().setScale(2, RoundingMode.HALF_UP).toPlainString()
        ));

        if (c.getPromotionIngredientsUsed() != null && !c.getPromotionIngredientsUsed().isEmpty()) {
            sb.append(" Took advantage of current promotions on: ")
              .append(String.join(", ", c.getPromotionIngredientsUsed()))
              .append(".");
        }

        if (c.getSwappedOutMealNames() != null && !c.getSwappedOutMealNames().isEmpty()) {
            sb.append(" Left out pricier options (")
              .append(String.join(", ", c.getSwappedOutMealNames()))
              .append(") to stay within budget.");
        }

        return sb.toString();
    }
}
