package com.levelup.repository;
import com.levelup.entity.ProgrammeExercise;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProgrammeExerciseRepository extends JpaRepository<ProgrammeExercise,UUID>{
 List<ProgrammeExercise> findByProgrammeDayIdOrderByExerciseOrderAsc(UUID programmeDayId);
}
