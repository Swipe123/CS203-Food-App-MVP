package com.foodapp.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "dietary_preferences")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DietaryPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name; // e.g. VEGETARIAN, VEGAN, HIGH_PROTEIN, OMNIVORE, LOW_CARB

    private String description;
}
