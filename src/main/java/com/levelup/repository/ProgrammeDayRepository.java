package com.levelup.repository;
import com.levelup.entity.ProgrammeDay;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProgrammeDayRepository extends JpaRepository<ProgrammeDay,UUID>{
 List<ProgrammeDay> findByWeekIdOrderByDayOfWeekAsc(UUID weekId);
}
