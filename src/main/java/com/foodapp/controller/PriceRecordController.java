package com.foodapp.controller;

import com.foodapp.dto.request.PriceRecordRequest;
import com.foodapp.model.Ingredient;
import com.foodapp.model.PriceAlert;
import com.foodapp.model.PriceRecord;
import com.foodapp.repository.IngredientRepository;
import com.foodapp.repository.PriceRecordRepository;
import com.foodapp.service.PriceChangeAnalysisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/price-records")
@RequiredArgsConstructor
public class PriceRecordController {

    private final PriceRecordRepository priceRecordRepository;
    private final IngredientRepository ingredientRepository;
    private final PriceChangeAnalysisService priceChangeAnalysisService;

    @GetMapping("/ingredient/{ingredientId}")
    public List<PriceRecord> history(@PathVariable Long ingredientId) {
        return priceRecordRepository.findByIngredientIdOrderByEffectiveDateDesc(ingredientId);
    }

    /**
     * Admin adds a new observed price/promotion. This is the "world changes" entry point:
     * it triggers signal-vs-noise analysis and generates alerts for affected users.
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PriceRecordCreationResult create(@Valid @RequestBody PriceRecordRequest request) {
        Ingredient ingredient = ingredientRepository.findById(request.getIngredientId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient not found"));

        PriceRecord record = new PriceRecord();
        record.setIngredient(ingredient);
        record.setStore(request.getStore());
        record.setPrice(request.getPrice());
        record.setPromotion(request.isPromotion());
        record.setEffectiveDate(request.getEffectiveDate() != null ? request.getEffectiveDate() : LocalDate.now());
        record = priceRecordRepository.save(record);

        List<PriceAlert> alerts = priceChangeAnalysisService.analyseNewPriceRecord(record);
        return new PriceRecordCreationResult(record, alerts);
    }

    public record PriceRecordCreationResult(PriceRecord priceRecord, List<PriceAlert> alertsGenerated) {}
}
