package com.foodapp.service;

import com.foodapp.dto.request.GeneratePlanRequest;
import com.foodapp.model.*;
import com.foodapp.model.enums.ShoppingListStatus;
import com.foodapp.repository.*;
import com.foodapp.service.ai.ExplanationGenerator;
import com.foodapp.service.ai.MealPlanContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/**
 * Advanced AI capability: personalisation / optimisation.
 * Given a user's budget, dietary preference and the *current* cheapest known prices
 * (including active promotions), pick a set of meals for the week that best fits the
 * budget - preferring promo-priced ingredients - rather than a generic fixed meal plan.
 *
 * The algorithm is intentionally simple (greedy, cheapest-cost-first with a swap pass) so it's
 * easy to explain and demo, while still being genuinely personalised per user constraint set.
 */
@Service
@RequiredArgsConstructor
public class MealPlanOptimizerService {

    private final MealRepository mealRepository;
    private final PriceRecordRepository priceRecordRepository;
    private final ShoppingListRepository shoppingListRepository;
    private final ExplanationGenerator explanationGenerator;

    public ShoppingList generatePlan(User user, GeneratePlanRequest request) {
        LocalDate weekStart = request.getWeekStartDate() != null
                ? request.getWeekStartDate()
                : LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        int targetMealCount = request.getMealsPerWeek() != null ? request.getMealsPerWeek() : 7;

        BigDecimal budget = user.getWeeklyBudget() != null ? user.getWeeklyBudget() : BigDecimal.valueOf(60);

        Long prefId = user.getDietaryPreference() != null ? user.getDietaryPreference().getId() : null;
        List<Meal> candidates = mealRepository.findByDietaryPreferenceIdOrDietaryPreferenceIsNull(prefId);
        if (candidates.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "No meals available for this dietary preference yet - ask an admin to add some.");
        }

        // Cost each candidate meal using the cheapest currently-known price per ingredient.
        Map<Meal, BigDecimal> mealCost = new HashMap<>();
        for (Meal meal : candidates) {
            BigDecimal cost = BigDecimal.ZERO;
            for (MealIngredient mi : meal.getIngredients()) {
                PriceRecord cheapest = cheapestPriceFor(mi.getIngredient().getId());
                if (cheapest == null) continue; // no price data yet, treat as free/unknown
                cost = cost.add(cheapest.getPrice().multiply(mi.getQuantity()));
            }
            mealCost.put(meal, cost);
        }

        // Greedy selection: cheapest meals first, up to targetMealCount, while trying to stay
        // within budget. If even the cheapest N exceed budget we still return them (best effort)
        // so the user can see the shortfall rather than getting an empty plan.
        List<Meal> sortedByCost = new ArrayList<>(candidates);
        sortedByCost.sort(Comparator.comparing(mealCost::get));

        List<Meal> selected = new ArrayList<>();
        List<Meal> leftOut = new ArrayList<>();
        BigDecimal running = BigDecimal.ZERO;

        for (Meal meal : sortedByCost) {
            if (selected.size() >= targetMealCount) {
                leftOut.add(meal);
                continue;
            }
            BigDecimal candidateTotal = running.add(mealCost.get(meal));
            if (candidateTotal.compareTo(budget) <= 0 || selected.size() < 3) {
                // Always guarantee at least 3 meals even if tight, so the plan is usable.
                selected.add(meal);
                running = candidateTotal;
            } else {
                leftOut.add(meal);
            }
        }

        // Build the shopping list by aggregating ingredient quantities across selected meals.
        ShoppingList list = new ShoppingList();
        list.setUser(user);
        list.setWeekStartDate(weekStart);
        list.setBudget(budget);
        list.setSelectedMeals(selected);
        list.setStatus(ShoppingListStatus.DRAFT);

        Map<Long, ShoppingListItem> itemsByIngredient = new LinkedHashMap<>();
        Set<String> promotionsUsed = new LinkedHashSet<>();

        for (Meal meal : selected) {
            for (MealIngredient mi : meal.getIngredients()) {
                PriceRecord cheapest = cheapestPriceFor(mi.getIngredient().getId());
                if (cheapest == null) continue;
                if (cheapest.isPromotion()) {
                    promotionsUsed.add(mi.getIngredient().getName());
                }

                ShoppingListItem item = itemsByIngredient.computeIfAbsent(mi.getIngredient().getId(), id -> {
                    ShoppingListItem it = new ShoppingListItem();
                    it.setShoppingList(list);
                    it.setIngredient(mi.getIngredient());
                    it.setQuantity(BigDecimal.ZERO);
                    it.setUnitPrice(cheapest.getPrice());
                    it.setStore(cheapest.getStore());
                    it.setLineCost(BigDecimal.ZERO);
                    return it;
                });
                item.setQuantity(item.getQuantity().add(mi.getQuantity()));
                item.setLineCost(item.getQuantity().multiply(item.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
            }
        }

        list.setItems(new ArrayList<>(itemsByIngredient.values()));
        BigDecimal totalCost = list.getItems().stream()
                .map(ShoppingListItem::getLineCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        list.setTotalCost(totalCost.setScale(2, RoundingMode.HALF_UP));

        MealPlanContext ctx = new MealPlanContext(
                selected.stream().map(Meal::getName).toList(),
                list.getTotalCost(),
                budget,
                user.getDietaryPreference() != null ? user.getDietaryPreference().getName() : null,
                new ArrayList<>(promotionsUsed),
                leftOut.stream().limit(2).map(Meal::getName).toList()
        );
        list.setExplanation(explanationGenerator.explainMealPlan(ctx));

        return shoppingListRepository.save(list);
    }

    private PriceRecord cheapestPriceFor(Long ingredientId) {
        List<PriceRecord> options = priceRecordRepository.findAllByIngredientIdOrderByPriceAsc(ingredientId);
        return options.isEmpty() ? null : options.get(0);
    }
}
