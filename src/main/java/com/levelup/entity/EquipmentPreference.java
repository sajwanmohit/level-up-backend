package com.levelup.entity;

import jakarta.persistence.*;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "equipment_preference")
public class EquipmentPreference {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "profile_id", nullable = false)
    private FitnessProfile profile;
    @Column(nullable = false, length = 80) private String equipment;
    protected EquipmentPreference() {}
    public EquipmentPreference(FitnessProfile profile, String equipment) { this.profile = profile; this.equipment = equipment; }
    public UUID getId() { return id; }
    public String getEquipment() { return equipment; }
}
