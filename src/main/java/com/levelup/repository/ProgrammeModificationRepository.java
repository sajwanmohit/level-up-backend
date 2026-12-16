package com.levelup.repository;

import com.levelup.entity.ProgrammeModification;
import com.levelup.entity.ProgrammeModificationStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProgrammeModificationRepository extends JpaRepository<ProgrammeModification, UUID> {
    List<ProgrammeModification> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<ProgrammeModification> findByUserIdAndStatusOrderByCreatedAtDesc(
            UUID userId, ProgrammeModificationStatus status);
}
