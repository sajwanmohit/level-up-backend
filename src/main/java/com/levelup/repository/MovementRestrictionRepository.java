package com.levelup.repository;
import com.levelup.entity.MovementRestriction;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MovementRestrictionRepository extends JpaRepository<MovementRestriction, UUID> {
    List<MovementRestriction> findByProfileId(UUID profileId);
    void deleteByProfileId(UUID profileId);
}
