package com.levelup.repository;
import com.levelup.entity.PreferredTrainingDay;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PreferredTrainingDayRepository extends JpaRepository<PreferredTrainingDay, UUID> {
    List<PreferredTrainingDay> findByProfileId(UUID profileId);
    void deleteByProfileId(UUID profileId);
}
