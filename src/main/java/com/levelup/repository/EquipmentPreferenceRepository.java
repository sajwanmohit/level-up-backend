package com.levelup.repository;
import com.levelup.entity.EquipmentPreference;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EquipmentPreferenceRepository extends JpaRepository<EquipmentPreference, UUID> {
    List<EquipmentPreference> findByProfileId(UUID profileId);
    void deleteByProfileId(UUID profileId);
}
