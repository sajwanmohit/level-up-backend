package com.levelup.repository;

import com.levelup.entity.NutritionMeal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NutritionMealRepository extends JpaRepository<NutritionMeal, UUID> {
    List<NutritionMeal> findByUserIdAndMealDateOrderByCreatedAtAsc(UUID userId, LocalDate mealDate);
}
