package com.levelup.repository;
import com.levelup.entity.ScheduledWorkout;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ScheduledWorkoutRepository extends JpaRepository<ScheduledWorkout,UUID>{
 List<ScheduledWorkout> findByUserIdAndWeekStartOrderByOriginalDateAsc(UUID userId,LocalDate weekStart);
 List<ScheduledWorkout> findByUserIdAndOriginalDateBetweenOrderByOriginalDateAsc(UUID userId,LocalDate from,LocalDate to);
}
