package com.levelup.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
public final class BodyWeightDtos {
    private BodyWeightDtos(){}
    public record EntryRequest(@NotNull LocalDate date,@DecimalMin("0.01") @Digits(integer=5,fraction=2) BigDecimal weight,
                               @NotBlank @Pattern(regexp="KG|LB") String unit){}
    public record EntryResponse(UUID id,LocalDate date,BigDecimal weight,String unit){}
}
