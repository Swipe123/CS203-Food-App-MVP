package com.foodapp.controller;

import com.foodapp.model.DietaryPreference;
import com.foodapp.repository.DietaryPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/dietary-preferences")
@RequiredArgsConstructor
public class DietaryPreferenceController {

    private final DietaryPreferenceRepository repository;

    @GetMapping
    public List<DietaryPreference> all() {
        return repository.findAll();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public DietaryPreference create(@RequestBody DietaryPreference preference) {
        preference.setId(null);
        return repository.save(preference);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public DietaryPreference update(@PathVariable Long id, @RequestBody DietaryPreference update) {
        DietaryPreference existing = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        existing.setName(update.getName());
        existing.setDescription(update.getDescription());
        return repository.save(existing);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
