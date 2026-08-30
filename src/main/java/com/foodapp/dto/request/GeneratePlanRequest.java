package com.foodapp.dto.request;

import lombok.Data;

import java.time.LocalDate;

@Data
public class GeneratePlanRequest {
    private LocalDate weekStartDate; // defaults to next Monday if omitted
    private Integer mealsPerWeek;    // defaults to 7 if omitted
}
