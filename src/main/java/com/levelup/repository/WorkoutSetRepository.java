package com.levelup.repository;

import com.levelup.entity.WorkoutSet;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutSetRepository extends JpaRepository<WorkoutSet, UUID> {
    List<WorkoutSet> findByExerciseSessionIdOrderBySetNumber(UUID sessionId);
    List<WorkoutSet> findByExerciseSessionExerciseIdAndExerciseSessionWorkoutUserId(UUID exerciseId, UUID userId);

    @Query("""
            select w.workoutDate as workoutDate, count(ws.id) as totalSets,
                   coalesce(sum(ws.reps), 0) as totalRepetitions,
                   coalesce(sum(ws.weight * ws.reps), 0) as totalVolume
            from WorkoutSet ws
            join ws.exerciseSession s
            join s.workout w
            where w.user.id = :userId and w.completedAt is not null
              and w.workoutDate between :from and :to and ws.warmup = false
            group by w.workoutDate
            order by w.workoutDate
            """)
    List<WorkoutDailyMetrics> completedWorkoutMetricsByDate(
            @Param("userId") UUID userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select coalesce(sum(ws.weight * ws.reps), 0)
            from WorkoutSet ws
            join ws.exerciseSession s
            join s.workout w
            where w.user.id = :userId and w.completedAt is not null and ws.warmup = false
            """)
    BigDecimal completedWorkoutVolume(@Param("userId") UUID userId);
}
