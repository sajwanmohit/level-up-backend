package com.levelup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "nutrition_food_entry")
public class NutritionFoodEntry {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meal_id", nullable = false) private NutritionMeal meal;
    @Column(name = "food_order", nullable = false) private int foodOrder;
    @Column(nullable = false, length = 160) private String name;
    @Column(name = "serving_size", length = 80) private String servingSize;
    @Column(nullable = false, precision = 9, scale = 2) private BigDecimal calories;
    @Column(nullable = false, precision = 9, scale = 2) private BigDecimal protein;
    @Column(nullable = false, precision = 9, scale = 2) private BigDecimal carbohydrates;
    @Column(nullable = false, precision = 9, scale = 2) private BigDecimal fat;
    @Column(nullable = false, precision = 9, scale = 2) private BigDecimal fibre;

    protected NutritionFoodEntry() {}

    public NutritionFoodEntry(NutritionMeal meal, int foodOrder, String name, String servingSize,
                              BigDecimal calories, BigDecimal protein, BigDecimal carbohydrates,
                              BigDecimal fat, BigDecimal fibre) {
        this.meal = meal;
        this.foodOrder = foodOrder;
        this.name = name;
        this.servingSize = servingSize;
        this.calories = calories;
        this.protein = protein;
        this.carbohydrates = carbohydrates;
        this.fat = fat;
        this.fibre = fibre;
    }

    public UUID getId() { return id; }
    public int getFoodOrder() { return foodOrder; }
    public String getName() { return name; }
    public String getServingSize() { return servingSize; }
    public BigDecimal getCalories() { return calories; }
    public BigDecimal getProtein() { return protein; }
    public BigDecimal getCarbohydrates() { return carbohydrates; }
    public BigDecimal getFat() { return fat; }
    public BigDecimal getFibre() { return fibre; }
}
