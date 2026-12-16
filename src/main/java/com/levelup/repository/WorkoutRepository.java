package com.levelup.repository;

import com.levelup.entity.Workout;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutRepository extends JpaRepository<Workout, UUID> {
    List<Workout> findByUserIdAndWorkoutDateBetweenOrderByWorkoutDateDesc(UUID userId, LocalDate from, LocalDate to);
    List<Workout> findByUserIdOrderByWorkoutDateDesc(UUID userId);

    long countByUserId(UUID userId);
    long countByUserIdAndCompletedAtIsNotNull(UUID userId);
    long countByUserIdAndCompletedAtIsNotNullAndWorkoutDateBetween(UUID userId, LocalDate from, LocalDate to);

    @Query("""
            select w.workoutDate as workoutDate, count(w.id) as workoutCount
            from Workout w
            where w.user.id = :userId and w.completedAt is not null
              and w.workoutDate between :from and :to
            group by w.workoutDate
            order by w.workoutDate
            """)
    List<WorkoutCountByDate> completedWorkoutCountsByDate(
            @Param("userId") UUID userId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
