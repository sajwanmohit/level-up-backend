package com.levelup.repository;

import com.levelup.entity.FitnessProfile;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FitnessProfileRepository extends JpaRepository<FitnessProfile, UUID> {
    Optional<FitnessProfile> findByUserId(UUID userId);
}
