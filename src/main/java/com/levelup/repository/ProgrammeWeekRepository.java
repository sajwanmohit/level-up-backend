package com.levelup.repository;
import com.levelup.entity.ProgrammeWeek;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProgrammeWeekRepository extends JpaRepository<ProgrammeWeek,UUID>{
 List<ProgrammeWeek> findByProgrammeIdOrderByWeekNumberAsc(UUID programmeId);
}
