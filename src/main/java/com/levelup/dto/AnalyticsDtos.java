package com.levelup.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record WorkoutPoint(LocalDate periodStart, long workoutCount, long totalSets,
                               long totalRepetitions, BigDecimal totalVolume) {}

    public record WorkoutAnalytics(LocalDate from, LocalDate to, String interval, long totalWorkouts,
                                   long totalSets, long totalRepetitions, BigDecimal totalVolume,
                                   List<WorkoutPoint> history) {}

    public record NutritionPoint(LocalDate date, BigDecimal calories, BigDecimal protein,
                                 BigDecimal carbohydrates, BigDecimal fats, BigDecimal fibre) {}

    public record NutritionAnalytics(LocalDate from, LocalDate to, long daysLogged,
                                     BigDecimal averageCalories, BigDecimal averageProtein,
                                     BigDecimal averageCarbohydrates, BigDecimal averageFats,
                                     BigDecimal averageFibre, List<NutritionPoint> history) {}

    public record Dashboard(long totalWorkouts, long totalPrs, BigDecimal totalVolume, long exerciseCount,
                            LocalDate asOf, long completedWorkouts, long weeklyWorkoutFrequency,
                            com.levelup.dto.BodyWeightDtos.EntryResponse latestBodyWeight,
                            com.levelup.dto.NutritionDtos.EntryResponse currentNutrition,
                            List<com.levelup.dto.ApiDtos.PRResponse> recentPersonalRecords,
                            List<WorkoutPoint> recentVolumeTrend) {}
}
