package com.levelup.repository;
import com.levelup.entity.NutritionLog;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface NutritionLogRepository extends JpaRepository<NutritionLog,UUID>{
 Optional<NutritionLog> findByUserIdAndLogDate(UUID userId,LocalDate date);
 boolean existsByUserIdAndLogDate(UUID userId,LocalDate date);
 List<NutritionLog> findByUserIdAndLogDateBetweenOrderByLogDateAsc(UUID userId,LocalDate from,LocalDate to);
}
