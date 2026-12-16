package com.levelup.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
public final class NutritionDtos {
    private NutritionDtos(){}
    public record EntryRequest(@NotNull LocalDate date,
                               @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal calories,
                               @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal protein,
                               @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal carbohydrates,
                               @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal fats,
                               @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal fibre){}
    public record EntryResponse(UUID id,LocalDate date,BigDecimal calories,BigDecimal protein,
                                BigDecimal carbohydrates,BigDecimal fats,BigDecimal fibre){}
}
