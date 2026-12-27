package com.levelup.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "nutrition_meal")
public class NutritionMeal {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false) private User user;
    @Column(name = "meal_date", nullable = false) private LocalDate mealDate;
    @Column(nullable = false, length = 120) private String name;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @OneToMany(mappedBy = "meal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("foodOrder ASC") private List<NutritionFoodEntry> foods = new ArrayList<>();

    protected NutritionMeal() {}

    public NutritionMeal(User user, LocalDate mealDate, String name) {
        this.user = user;
        this.mealDate = mealDate;
        this.name = name;
    }

    public void addFood(NutritionFoodEntry food) {
        foods.add(food);
    }

    @PrePersist void createTimestamp() { createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public LocalDate getMealDate() { return mealDate; }
    public String getName() { return name; }
    public Instant getCreatedAt() { return createdAt; }
    public List<NutritionFoodEntry> getFoods() { return foods; }
}
