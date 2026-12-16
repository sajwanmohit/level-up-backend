package com.levelup.analytics;

import com.levelup.dto.AnalyticsDtos.Dashboard;
import com.levelup.dto.BodyWeightDtos.EntryResponse;
import com.levelup.dto.NutritionDtos;
import com.levelup.dto.ApiDtos.PRResponse;
import com.levelup.entity.BodyWeightEntry;
import com.levelup.entity.NutritionLog;
import com.levelup.repository.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardAnalyticsService {
    private final WorkoutRepository workouts;
    private final WorkoutSetRepository sets;
    private final ExerciseSessionRepository sessions;
    private final PersonalRecordRepository records;
    private final BodyWeightEntryRepository bodyWeights;
    private final NutritionLogRepository nutrition;
    private final RangeAnalyticsService rangeAnalytics;

    public DashboardAnalyticsService(WorkoutRepository workouts, WorkoutSetRepository sets,
                                    ExerciseSessionRepository sessions, PersonalRecordRepository records,
                                    BodyWeightEntryRepository bodyWeights, NutritionLogRepository nutrition,
                                    RangeAnalyticsService rangeAnalytics) {
        this.workouts = workouts;
        this.sets = sets;
        this.sessions = sessions;
        this.records = records;
        this.bodyWeights = bodyWeights;
        this.nutrition = nutrition;
        this.rangeAnalytics = rangeAnalytics;
    }

    public Dashboard dashboard(UUID userId) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        BodyWeightEntry latestWeight = bodyWeights.findFirstByUserIdOrderByEntryDateDesc(userId).orElse(null);
        NutritionLog todaysNutrition = nutrition.findByUserIdAndLogDate(userId, today).orElse(null);
        NutritionDtos.EntryResponse nutritionResponse = todaysNutrition == null ? null
                : new NutritionDtos.EntryResponse(todaysNutrition.getId(), todaysNutrition.getLogDate(),
                        todaysNutrition.getCalories(), todaysNutrition.getProtein(), todaysNutrition.getCarbohydrates(),
                        todaysNutrition.getFats(), todaysNutrition.getFibre());
        EntryResponse weightResponse = latestWeight == null ? null
                : new EntryResponse(latestWeight.getId(), latestWeight.getEntryDate(), latestWeight.getWeight(), latestWeight.getUnit());

        return new Dashboard(workouts.countByUserId(userId), records.countByUserId(userId),
                sets.completedWorkoutVolume(userId), sessions.countDistinctExercisesByUserId(userId), today,
                workouts.countByUserIdAndCompletedAtIsNotNull(userId),
                workouts.countByUserIdAndCompletedAtIsNotNullAndWorkoutDateBetween(userId, weekStart, weekEnd),
                weightResponse, nutritionResponse,
                records.findTop5ByUserIdOrderByAchievedAtDesc(userId).stream().map(PRResponse::from).toList(),
                rangeAnalytics.workouts(userId, today.minusDays(29), today, "DAILY").history());
    }
}
