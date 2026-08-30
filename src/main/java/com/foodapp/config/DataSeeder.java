package com.foodapp.config;

import com.foodapp.model.*;
import com.foodapp.model.enums.Role;
import com.foodapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Seeds a small but realistic dataset on first boot so the MVP is demoable immediately:
 * dietary preferences, ingredients, two weeks of (simulated) price history including a
 * promotion and a price spike, a handful of meals, and two demo user accounts mirroring
 * the two example personas from the project brief (tight-budget vegetarian vs.
 * higher-budget high-protein eater).
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final DietaryPreferenceRepository dietaryPreferenceRepository;
    private final IngredientRepository ingredientRepository;
    private final PriceRecordRepository priceRecordRepository;
    private final MealRepository mealRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return; // already seeded
        }

        Map<String, DietaryPreference> prefs = seedDietaryPreferences();
        Map<String, Ingredient> ingredients = seedIngredients();
        seedPriceHistory(ingredients);
        seedMeals(ingredients, prefs);
        seedUsers(prefs);
    }

    private Map<String, DietaryPreference> seedDietaryPreferences() {
        Map<String, DietaryPreference> map = new HashMap<>();
        List<String[]> defs = List.of(
                new String[]{"VEGETARIAN", "No meat or fish"},
                new String[]{"VEGAN", "No animal products"},
                new String[]{"HIGH_PROTEIN", "Protein-focused meals"},
                new String[]{"OMNIVORE", "No restrictions"}
        );
        for (String[] d : defs) {
            DietaryPreference p = new DietaryPreference();
            p.setName(d[0]);
            p.setDescription(d[1]);
            map.put(d[0], dietaryPreferenceRepository.save(p));
        }
        return map;
    }

    private Map<String, Ingredient> seedIngredients() {
        Map<String, Ingredient> map = new HashMap<>();
        List<Object[]> defs = List.of(
                new Object[]{"Chicken Breast", "kg", "protein"},
                new Object[]{"Salmon", "kg", "protein"},
                new Object[]{"Tofu", "kg", "protein"},
                new Object[]{"Egg", "piece", "protein"},
                new Object[]{"Rice", "kg", "grain"},
                new Object[]{"Pasta", "kg", "grain"},
                new Object[]{"Spinach", "kg", "vegetable"},
                new Object[]{"Broccoli", "kg", "vegetable"}
        );
        for (Object[] d : defs) {
            Ingredient i = new Ingredient();
            i.setName((String) d[0]);
            i.setUnit((String) d[1]);
            i.setCategory((String) d[2]);
            map.put(i.getName(), ingredientRepository.save(i));
        }
        return map;
    }

    private void seedPriceHistory(Map<String, Ingredient> ing) {
        LocalDate lastWeek = LocalDate.now().minusDays(7);
        LocalDate thisWeek = LocalDate.now();
        String store = "FairPrice";

        // [name, lastWeekPrice, thisWeekPrice, thisWeekIsPromotion]
        List<Object[]> defs = List.of(
                new Object[]{"Chicken Breast", "7.50", "8.85", false},  // +18% price spike
                new Object[]{"Salmon", "12.00", "8.00", true},          // -33% promotion
                new Object[]{"Tofu", "2.50", "2.50", false},
                new Object[]{"Egg", "0.25", "0.27", false},
                new Object[]{"Rice", "3.00", "3.00", false},
                new Object[]{"Pasta", "2.80", "2.80", false},
                new Object[]{"Spinach", "4.00", "4.00", false},
                new Object[]{"Broccoli", "3.50", "3.50", false}
        );

        for (Object[] d : defs) {
            Ingredient ingredient = ing.get((String) d[0]);
            priceRecordRepository.save(new PriceRecord(null, ingredient, store,
                    new BigDecimal((String) d[1]), false, lastWeek));
            priceRecordRepository.save(new PriceRecord(null, ingredient, store,
                    new BigDecimal((String) d[2]), (boolean) d[3], thisWeek));
        }
    }

    private void seedMeals(Map<String, Ingredient> ing, Map<String, DietaryPreference> prefs) {
        seedMeal("Tofu Stir Fry", prefs.get("VEGETARIAN"), List.of(
                entry(ing.get("Tofu"), "0.30"), entry(ing.get("Broccoli"), "0.20"), entry(ing.get("Rice"), "0.20")));

        seedMeal("Veggie Pasta", prefs.get("VEGETARIAN"), List.of(
                entry(ing.get("Pasta"), "0.20"), entry(ing.get("Spinach"), "0.10"), entry(ing.get("Egg"), "2")));

        seedMeal("Tofu Curry Bowl", prefs.get("VEGETARIAN"), List.of(
                entry(ing.get("Tofu"), "0.30"), entry(ing.get("Rice"), "0.20"), entry(ing.get("Broccoli"), "0.15")));

        seedMeal("Grilled Chicken & Rice", prefs.get("HIGH_PROTEIN"), List.of(
                entry(ing.get("Chicken Breast"), "0.30"), entry(ing.get("Rice"), "0.20"), entry(ing.get("Broccoli"), "0.15")));

        seedMeal("Salmon & Spinach Bowl", prefs.get("HIGH_PROTEIN"), List.of(
                entry(ing.get("Salmon"), "0.25"), entry(ing.get("Spinach"), "0.15"), entry(ing.get("Rice"), "0.20")));

        seedMeal("Chicken Salad", prefs.get("HIGH_PROTEIN"), List.of(
                entry(ing.get("Chicken Breast"), "0.25"), entry(ing.get("Spinach"), "0.20")));

        seedMeal("Egg Fried Rice", null, List.of(
                entry(ing.get("Egg"), "3"), entry(ing.get("Rice"), "0.25"), entry(ing.get("Broccoli"), "0.10")));

        seedMeal("Simple Pasta & Egg", null, List.of(
                entry(ing.get("Pasta"), "0.25"), entry(ing.get("Egg"), "1")));
    }

    private Object[] entry(Ingredient ingredient, String qty) {
        return new Object[]{ingredient, new BigDecimal(qty)};
    }

    private void seedMeal(String name, DietaryPreference pref, List<Object[]> ingredientQtys) {
        Meal meal = new Meal();
        meal.setName(name);
        meal.setDietaryPreference(pref);
        for (Object[] iq : ingredientQtys) {
            MealIngredient mi = new MealIngredient();
            mi.setMeal(meal);
            mi.setIngredient((Ingredient) iq[0]);
            mi.setQuantity((BigDecimal) iq[1]);
            meal.getIngredients().add(mi);
        }
        mealRepository.save(meal);
    }

    private void seedUsers(Map<String, DietaryPreference> prefs) {
        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setRole(Role.ADMIN);
        admin.setWeeklyBudget(BigDecimal.valueOf(999));
        admin.setHouseholdSize(1);
        userRepository.save(admin);

        // Persona A from the brief: tight budget, vegetarian, likes simple/Asian-style food.
        User studentA = new User();
        studentA.setUsername("studentA");
        studentA.setPassword(passwordEncoder.encode("pass123"));
        studentA.setRole(Role.USER);
        studentA.setDietaryPreference(prefs.get("VEGETARIAN"));
        studentA.setWeeklyBudget(BigDecimal.valueOf(40));
        studentA.setHouseholdSize(1);
        userRepository.save(studentA);

        // Persona B from the brief: bigger budget, high-protein diet.
        User studentB = new User();
        studentB.setUsername("studentB");
        studentB.setPassword(passwordEncoder.encode("pass123"));
        studentB.setRole(Role.USER);
        studentB.setDietaryPreference(prefs.get("HIGH_PROTEIN"));
        studentB.setWeeklyBudget(BigDecimal.valueOf(100));
        studentB.setHouseholdSize(1);
        userRepository.save(studentB);
    }
}
