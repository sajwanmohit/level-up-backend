package com.levelup.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
public final class NutritionDtos {
    private NutritionDtos(){}
    public record EntryRequest(@NotNull LocalDate date,@DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal calories,
                               @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal protein,
                               @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal carbohydrates,
                               @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal fats,
                               @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal fibre){}
    public record EntryResponse(UUID id,LocalDate date,BigDecimal calories,BigDecimal protein,
                                BigDecimal carbohydrates,BigDecimal fats,BigDecimal fibre){}
}
