package com.foodapp.controller;

import com.foodapp.model.Meal;
import com.foodapp.repository.MealRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/meals")
@RequiredArgsConstructor
public class MealController {

    private final MealRepository repository;

    @GetMapping
    public List<Meal> all() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Meal get(@PathVariable Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Meal create(@RequestBody Meal meal) {
        meal.setId(null);
        meal.getIngredients().forEach(mi -> { mi.setId(null); mi.setMeal(meal); });
        return repository.save(meal);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
