package com.levelup.dto;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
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
    public record DailyResponse(LocalDate date,NutritionTotals consumed,NutritionTotals goals,
                                List<MealResponse> meals){}
    public record NutritionTotals(BigDecimal calories,BigDecimal protein,BigDecimal carbohydrates,
                                  BigDecimal fat,BigDecimal fibre){}
    public record MealRequest(@NotBlank @Size(max=120) String name,
                              @NotEmpty List<@Valid FoodRequest> foods){}
    public record FoodRequest(@NotBlank @Size(max=160) String name,
                              @Size(max=80) String servingSize,
                              @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal calories,
                              @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal protein,
                              @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal carbohydrates,
                              @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal fat,
                              @NotNull @DecimalMin("0") @Digits(integer=7,fraction=2) BigDecimal fibre){}
    public record MealResponse(UUID id,String name,List<FoodResponse> foods){}
    public record FoodResponse(UUID id,String name,String servingSize,BigDecimal calories,
                               BigDecimal protein,BigDecimal carbohydrates,BigDecimal fat,BigDecimal fibre){}
}
