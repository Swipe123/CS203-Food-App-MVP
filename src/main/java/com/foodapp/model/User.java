package com.foodapp.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.foodapp.model.enums.Role;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @JsonIgnore
    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.USER;

    @ManyToOne
    @JoinColumn(name = "dietary_preference_id")
    private DietaryPreference dietaryPreference;

    @Column(name = "weekly_budget", precision = 10, scale = 2)
    private BigDecimal weeklyBudget = BigDecimal.valueOf(60);

    @Column(name = "household_size")
    private Integer householdSize = 1;
}
