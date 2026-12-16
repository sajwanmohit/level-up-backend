package com.levelup.repository;

import com.levelup.entity.AdaptiveObservation;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdaptiveObservationRepository extends JpaRepository<AdaptiveObservation, UUID> {
    List<AdaptiveObservation> findByUserIdOrderByObservedAtDesc(UUID userId);
}
