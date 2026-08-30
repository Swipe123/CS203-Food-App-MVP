package com.foodapp.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PriceRecordRequest {

    @NotNull
    private Long ingredientId;

    @NotBlank
    private String store;

    @NotNull
    private BigDecimal price;

    private boolean promotion = false;

    private LocalDate effectiveDate; // defaults to today if omitted
}
