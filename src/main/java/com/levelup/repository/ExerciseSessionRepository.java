package com.levelup.repository;

import com.levelup.entity.ExerciseSession;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExerciseSessionRepository extends JpaRepository<ExerciseSession, UUID> {
    List<ExerciseSession> findByWorkoutIdOrderByExerciseOrder(UUID workoutId);
    List<ExerciseSession> findByExerciseIdAndWorkoutUserIdOrderByWorkoutWorkoutDateAsc(UUID exerciseId, UUID userId);
    int countByWorkoutId(UUID workoutId);
    @Query("select count(distinct s.exercise.id) from ExerciseSession s where s.workout.user.id = :userId")
    long countDistinctExercisesByUserId(@Param("userId") UUID userId);
}
