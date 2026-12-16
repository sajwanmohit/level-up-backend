package com.levelup.analytics;

import com.levelup.dto.AnalyticsDtos.*;
import com.levelup.entity.NutritionLog;
import com.levelup.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RangeAnalyticsService {
    private final WorkoutRepository workouts;
    private final WorkoutSetRepository sets;
    private final NutritionLogRepository nutrition;

    public RangeAnalyticsService(WorkoutRepository workouts, WorkoutSetRepository sets, NutritionLogRepository nutrition) {
        this.workouts = workouts;
        this.sets = sets;
        this.nutrition = nutrition;
    }

    public WorkoutAnalytics workouts(UUID userId, LocalDate from, LocalDate to, String interval) {
        requireRange(from, to);
        Interval selected = Interval.parse(interval);
        Map<LocalDate, MutableWorkoutPoint> buckets = new TreeMap<>();
        for (WorkoutCountByDate row : workouts.completedWorkoutCountsByDate(userId, from, to)) {
            buckets.computeIfAbsent(selected.bucket(row.getWorkoutDate()), ignored -> new MutableWorkoutPoint())
                    .workoutCount += row.getWorkoutCount();
        }
        for (WorkoutDailyMetrics row : sets.completedWorkoutMetricsByDate(userId, from, to)) {
            MutableWorkoutPoint point = buckets.computeIfAbsent(selected.bucket(row.getWorkoutDate()), ignored -> new MutableWorkoutPoint());
            point.totalSets += row.getTotalSets();
            point.totalRepetitions += row.getTotalRepetitions();
            point.totalVolume = point.totalVolume.add(row.getTotalVolume());
        }

        List<WorkoutPoint> history = new ArrayList<>();
        long totalWorkouts = 0, totalSets = 0, totalRepetitions = 0;
        BigDecimal totalVolume = BigDecimal.ZERO;
        for (LocalDate bucket = selected.bucket(from); !bucket.isAfter(to); bucket = selected.next(bucket)) {
            MutableWorkoutPoint point = buckets.getOrDefault(bucket, new MutableWorkoutPoint());
            history.add(new WorkoutPoint(bucket, point.workoutCount, point.totalSets, point.totalRepetitions, point.totalVolume));
            totalWorkouts += point.workoutCount;
            totalSets += point.totalSets;
            totalRepetitions += point.totalRepetitions;
            totalVolume = totalVolume.add(point.totalVolume);
        }
        return new WorkoutAnalytics(from, to, selected.name(), totalWorkouts, totalSets, totalRepetitions, totalVolume, history);
    }

    public NutritionAnalytics nutrition(UUID userId, LocalDate from, LocalDate to) {
        requireRange(from, to);
        List<NutritionLog> entries = nutrition.findByUserIdAndLogDateBetweenOrderByLogDateAsc(userId, from, to);
        Map<LocalDate, NutritionLog> byDate = new HashMap<>();
        entries.forEach(entry -> byDate.put(entry.getLogDate(), entry));
        List<NutritionPoint> history = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            NutritionLog entry = byDate.get(date);
            history.add(entry == null
                    ? new NutritionPoint(date, null, null, null, null, null)
                    : new NutritionPoint(date, entry.getCalories(), entry.getProtein(), entry.getCarbohydrates(),
                            entry.getFats(), entry.getFibre()));
        }
        return new NutritionAnalytics(from, to, entries.size(),
                average(entries, NutritionLog::getCalories), average(entries, NutritionLog::getProtein),
                average(entries, NutritionLog::getCarbohydrates), average(entries, NutritionLog::getFats),
                average(entries, NutritionLog::getFibre), history);
    }

    private BigDecimal average(List<NutritionLog> entries, java.util.function.Function<NutritionLog, BigDecimal> value) {
        if (entries.isEmpty()) return null;
        return entries.stream().map(value).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(entries.size()), 2, RoundingMode.HALF_UP);
    }

    private void requireRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from))
            throw new IllegalArgumentException("Provide a valid from/to date range");
    }

    private enum Interval {
        DAILY, WEEKLY, MONTHLY;

        static Interval parse(String value) {
            try {
                return value == null ? DAILY : valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("interval must be DAILY, WEEKLY, or MONTHLY");
            }
        }

        LocalDate bucket(LocalDate date) {
            return switch (this) {
                case DAILY -> date;
                case WEEKLY -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                case MONTHLY -> date.withDayOfMonth(1);
            };
        }

        LocalDate next(LocalDate date) {
            return switch (this) {
                case DAILY -> date.plusDays(1);
                case WEEKLY -> date.plusWeeks(1);
                case MONTHLY -> date.plusMonths(1);
            };
        }
    }

    private static final class MutableWorkoutPoint {
        private long workoutCount;
        private long totalSets;
        private long totalRepetitions;
        private BigDecimal totalVolume = BigDecimal.ZERO;
    }
}
