package com.foodapp.repository;

import com.foodapp.model.DietaryPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DietaryPreferenceRepository extends JpaRepository<DietaryPreference, Long> {
    Optional<DietaryPreference> findByName(String name);
}
