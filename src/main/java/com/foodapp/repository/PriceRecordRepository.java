package com.foodapp.repository;

import com.foodapp.model.Ingredient;
import com.foodapp.model.PriceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PriceRecordRepository extends JpaRepository<PriceRecord, Long> {

    List<PriceRecord> findByIngredientOrderByEffectiveDateDesc(Ingredient ingredient);

    List<PriceRecord> findByIngredientIdOrderByEffectiveDateDesc(Long ingredientId);

    // Cheapest currently-known price for an ingredient (used by the meal plan optimizer)
    List<PriceRecord> findAllByIngredientIdOrderByPriceAsc(Long ingredientId);
}
