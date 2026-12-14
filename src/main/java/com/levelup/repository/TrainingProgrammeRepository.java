package com.levelup.repository;
import com.levelup.entity.ProgrammeStatus;
import com.levelup.entity.TrainingProgramme;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TrainingProgrammeRepository extends JpaRepository<TrainingProgramme,UUID>{
 Optional<TrainingProgramme> findFirstByUserIdAndStatusOrderByVersionDesc(UUID userId,ProgrammeStatus status);
 List<TrainingProgramme> findByUserIdOrderByVersionDesc(UUID userId);
 Optional<TrainingProgramme> findTopByUserIdOrderByVersionDesc(UUID userId);
}
