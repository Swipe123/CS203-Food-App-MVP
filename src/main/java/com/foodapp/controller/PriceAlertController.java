package com.foodapp.controller;

import com.foodapp.model.PriceAlert;
import com.foodapp.model.User;
import com.foodapp.repository.PriceAlertRepository;
import com.foodapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/price-alerts")
@RequiredArgsConstructor
public class PriceAlertController {

    private final PriceAlertRepository priceAlertRepository;
    private final UserRepository userRepository;

    @GetMapping("/me")
    public List<PriceAlert> myAlerts(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return priceAlertRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @PostMapping("/{id}/ack")
    public PriceAlert acknowledge(Authentication auth, @PathVariable Long id) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        PriceAlert alert = priceAlertRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!alert.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        alert.setAcknowledged(true);
        return priceAlertRepository.save(alert);
    }
}
