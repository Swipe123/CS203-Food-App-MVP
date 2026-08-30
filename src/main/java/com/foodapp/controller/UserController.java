package com.foodapp.controller;

import com.foodapp.dto.request.UpdateProfileRequest;
import com.foodapp.model.DietaryPreference;
import com.foodapp.model.User;
import com.foodapp.repository.DietaryPreferenceRepository;
import com.foodapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final DietaryPreferenceRepository dietaryPreferenceRepository;

    @GetMapping("/me")
    public User me(Authentication auth) {
        return current(auth);
    }

    @PutMapping("/me")
    public User updateMe(Authentication auth, @RequestBody UpdateProfileRequest request) {
        User user = current(auth);
        if (request.getWeeklyBudget() != null) user.setWeeklyBudget(request.getWeeklyBudget());
        if (request.getHouseholdSize() != null) user.setHouseholdSize(request.getHouseholdSize());
        if (request.getDietaryPreference() != null) {
            DietaryPreference pref = dietaryPreferenceRepository.findByName(request.getDietaryPreference().toUpperCase())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown dietary preference"));
            user.setDietaryPreference(pref);
        }
        return userRepository.save(user);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<User> all() {
        return userRepository.findAll();
    }

    private User current(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
