package com.foodapp.service;

import com.foodapp.model.*;
import com.foodapp.model.enums.ShoppingListStatus;
import com.foodapp.repository.*;
import com.foodapp.service.ai.ExplanationGenerator;
import com.foodapp.service.ai.PriceImpactContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Core "signal vs noise" logic: when a new price/promotion is recorded, decide whether it's
 * worth surfacing to each user, based on whether they actually need the ingredient soon and
 * how big the dollar impact is relative to their budget - not just "price changed".
 *
 * impact_score = |percent_change| * quantity_needed * old_price * budget_sensitivity
 * where budget_sensitivity is higher for users with a tighter weekly budget.
 */
@Service
@RequiredArgsConstructor
public class PriceChangeAnalysisService {

    private static final BigDecimal ALERT_THRESHOLD = BigDecimal.valueOf(2.0); // dollars

    private final PriceRecordRepository priceRecordRepository;
    private final UserRepository userRepository;
    private final ShoppingListRepository shoppingListRepository;
    private final PriceAlertRepository priceAlertRepository;
    private final ExplanationGenerator explanationGenerator;

    /**
     * Runs whenever a new price record is added. Compares it against the previous known price
     * for that ingredient/store and, for every user who currently has this ingredient in an
     * unconfirmed upcoming shopping list, decides whether the change is significant enough to
     * raise an alert.
     */
    public List<PriceAlert> analyseNewPriceRecord(PriceRecord newRecord) {
        List<PriceRecord> history = priceRecordRepository
                .findByIngredientIdOrderByEffectiveDateDesc(newRecord.getIngredient().getId());

        // history[0] is the record we just saved; the previous price is history[1] if present.
        if (history.size() < 2) {
            return List.of(); // no baseline yet, nothing to compare against
        }
        PriceRecord previous = history.get(1);

        BigDecimal oldPrice = previous.getPrice();
        BigDecimal newPrice = newRecord.getPrice();
        if (oldPrice.signum() == 0) {
            return List.of();
        }

        BigDecimal percentChange = newPrice.subtract(oldPrice)
                .divide(oldPrice, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));

        List<PriceAlert> alerts = new java.util.ArrayList<>();

        for (User user : userRepository.findAll()) {
            BigDecimal quantityNeeded = quantityNeededByUser(user, newRecord.getIngredient());
            boolean usedInPlan = quantityNeeded.signum() > 0;

            BigDecimal dollarImpact = percentChange.abs()
                    .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
                    .multiply(oldPrice)
                    .multiply(quantityNeeded);

            boolean tightBudget = user.getWeeklyBudget() != null
                    && user.getWeeklyBudget().compareTo(BigDecimal.valueOf(50)) <= 0;
            BigDecimal budgetSensitivity = tightBudget ? BigDecimal.valueOf(1.5) : BigDecimal.ONE;
            BigDecimal impactScore = dollarImpact.multiply(budgetSensitivity);

            // Noise filter: skip entirely if the ingredient isn't relevant to this user's plan,
            // or the dollar impact is too small to matter.
            if (!usedInPlan || impactScore.compareTo(ALERT_THRESHOLD) < 0) {
                continue;
            }

            PriceImpactContext ctx = new PriceImpactContext(
                    newRecord.getIngredient().getName(), newRecord.getStore(), oldPrice, newPrice,
                    percentChange, newRecord.isPromotion(), usedInPlan, quantityNeeded,
                    newRecord.getIngredient().getUnit(), dollarImpact, impactScore, tightBudget
            );
            String message = explanationGenerator.explainPriceImpact(ctx);

            PriceAlert alert = new PriceAlert();
            alert.setUser(user);
            alert.setIngredient(newRecord.getIngredient());
            alert.setOldPrice(oldPrice);
            alert.setNewPrice(newPrice);
            alert.setPercentChange(percentChange.setScale(2, RoundingMode.HALF_UP));
            alert.setImpactScore(impactScore.setScale(2, RoundingMode.HALF_UP));
            alert.setMessage(message);

            alerts.add(priceAlertRepository.save(alert));
        }

        return alerts;
    }

    private BigDecimal quantityNeededByUser(User user, Ingredient ingredient) {
        List<ShoppingList> upcoming = shoppingListRepository.findByUserIdOrderByWeekStartDateDesc(user.getId());
        BigDecimal total = BigDecimal.ZERO;

        for (ShoppingList list : upcoming) {
            if (list.getStatus() != ShoppingListStatus.DRAFT) {
                continue; // only unshopped, still-actionable plans count
            }
            for (ShoppingListItem item : list.getItems()) {
                if (item.getIngredient().getId().equals(ingredient.getId())) {
                    total = total.add(item.getQuantity());
                }
            }
        }
        return total;
    }
}
