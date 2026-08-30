package com.foodapp.repository;

import com.foodapp.model.Meal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MealRepository extends JpaRepository<Meal, Long> {
    List<Meal> findByDietaryPreferenceIdOrDietaryPreferenceIsNull(Long dietaryPreferenceId);
}
