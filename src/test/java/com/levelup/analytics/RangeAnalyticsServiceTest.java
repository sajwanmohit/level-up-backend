package com.levelup.analytics;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.levelup.entity.NutritionLog;
import com.levelup.entity.User;
import com.levelup.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RangeAnalyticsServiceTest {
    private final WorkoutRepository workouts = mock(WorkoutRepository.class);
    private final WorkoutSetRepository sets = mock(WorkoutSetRepository.class);
    private final NutritionLogRepository nutrition = mock(NutritionLogRepository.class);
    private final RangeAnalyticsService service = new RangeAnalyticsService(workouts, sets, nutrition);
    private final UUID userId = UUID.randomUUID();

    @Test
    void weeklyWorkoutAnalyticsAggregatesCompletedWorkoutMetrics() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        when(workouts.completedWorkoutCountsByDate(userId, monday, monday.plusDays(6)))
                .thenReturn(List.of(workoutCount(monday, 1), workoutCount(monday.plusDays(2), 2)));
        when(sets.completedWorkoutMetricsByDate(userId, monday, monday.plusDays(6)))
                .thenReturn(List.of(workoutMetrics(monday, 2, 15, "150"),
                        workoutMetrics(monday.plusDays(2), 1, 10, "100")));

        var result = service.workouts(userId, monday, monday.plusDays(6), "weekly");

        assertEquals(3, result.totalWorkouts());
        assertEquals(3, result.totalSets());
        assertEquals(25, result.totalRepetitions());
        assertEquals(new BigDecimal("250"), result.totalVolume());
        assertEquals(1, result.history().size());
        assertEquals(monday, result.history().getFirst().periodStart());
    }

    @Test
    void nutritionAnalyticsKeepsMissingDatesAsGapsAndAveragesLoggedDays() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = start.plusDays(2);
        User user = new User("Athlete", "athlete@example.com");
        when(nutrition.findByUserIdAndLogDateBetweenOrderByLogDateAsc(userId, start, end))
                .thenReturn(List.of(nutrition(user, start, "2000", "100"),
                        nutrition(user, end, "2400", "140")));

        var result = service.nutrition(userId, start, end);

        assertEquals(2, result.daysLogged());
        assertEquals(new BigDecimal("2200.00"), result.averageCalories());
        assertEquals(new BigDecimal("120.00"), result.averageProtein());
        assertEquals(3, result.history().size());
        assertNull(result.history().get(1).calories());
    }

    @Test
    void rejectsInvalidDateRangesAndIntervals() {
        LocalDate date = LocalDate.of(2026, 12, 1);

        assertThrows(IllegalArgumentException.class, () -> service.nutrition(userId, date, date.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> service.workouts(userId, date, date, "YEARLY"));
    }

    private WorkoutCountByDate workoutCount(LocalDate date, long count) {
        return new WorkoutCountByDate() {
            public LocalDate getWorkoutDate() { return date; }
            public Long getWorkoutCount() { return count; }
        };
    }

    private WorkoutDailyMetrics workoutMetrics(LocalDate date, long setsCount, long reps, String volume) {
        return new WorkoutDailyMetrics() {
            public LocalDate getWorkoutDate() { return date; }
            public Long getTotalSets() { return setsCount; }
            public Long getTotalRepetitions() { return reps; }
            public BigDecimal getTotalVolume() { return new BigDecimal(volume); }
        };
    }

    private NutritionLog nutrition(User user, LocalDate date, String calories, String protein) {
        return new NutritionLog(user, date, new BigDecimal(calories), new BigDecimal(protein),
                BigDecimal.TEN, BigDecimal.ONE, BigDecimal.valueOf(5));
    }
}
