package com.levelup.repository;
import com.levelup.entity.FitnessGoal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface FitnessGoalRepository extends JpaRepository<FitnessGoal, UUID> {
    List<FitnessGoal> findByProfileIdOrderByPriorityAsc(UUID profileId);
    void deleteByProfileId(UUID profileId);
}
