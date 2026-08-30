package com.foodapp.controller;

import com.foodapp.dto.request.GeneratePlanRequest;
import com.foodapp.model.ShoppingList;
import com.foodapp.model.User;
import com.foodapp.repository.ShoppingListRepository;
import com.foodapp.repository.UserRepository;
import com.foodapp.service.MealPlanOptimizerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/shopping-lists")
@RequiredArgsConstructor
public class ShoppingListController {

    private final ShoppingListRepository shoppingListRepository;
    private final UserRepository userRepository;
    private final MealPlanOptimizerService optimizerService;

    @GetMapping("/me")
    public List<ShoppingList> myLists(Authentication auth) {
        User user = currentUser(auth);
        return shoppingListRepository.findByUserIdOrderByWeekStartDateDesc(user.getId());
    }

    /** Advanced AI capability: generates a personalised, budget-optimised weekly plan. */
    @PostMapping("/generate")
    public ShoppingList generate(Authentication auth, @RequestBody(required = false) GeneratePlanRequest request) {
        User user = currentUser(auth);
        return optimizerService.generatePlan(user, request != null ? request : new GeneratePlanRequest());
    }

    @PostMapping("/{id}/confirm")
    public ShoppingList confirm(Authentication auth, @PathVariable Long id) {
        User user = currentUser(auth);
        ShoppingList list = shoppingListRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!list.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        list.setStatus(com.foodapp.model.enums.ShoppingListStatus.CONFIRMED);
        return shoppingListRepository.save(list);
    }

    private User currentUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
