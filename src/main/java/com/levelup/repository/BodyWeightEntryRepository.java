package com.levelup.repository;
import com.levelup.entity.BodyWeightEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BodyWeightEntryRepository extends JpaRepository<BodyWeightEntry,UUID>{
 Optional<BodyWeightEntry> findByUserIdAndEntryDate(UUID userId,LocalDate entryDate);
 Optional<BodyWeightEntry> findFirstByUserIdOrderByEntryDateDesc(UUID userId);
 List<BodyWeightEntry> findByUserIdAndEntryDateBetweenOrderByEntryDateAsc(UUID userId,LocalDate from,LocalDate to);
}
