package com.levelup.repository;
import com.levelup.entity.MusclePriority;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MusclePriorityRepository extends JpaRepository<MusclePriority, UUID> {
    List<MusclePriority> findByProfileIdOrderByPriorityAsc(UUID profileId);
    void deleteByProfileId(UUID profileId);
}
