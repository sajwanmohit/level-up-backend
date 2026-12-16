package com.levelup.entity;

import jakarta.persistence.*;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "muscle_priority")
public class MusclePriority {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "profile_id", nullable = false)
    private FitnessProfile profile;
    @Column(name = "muscle_group", nullable = false, length = 80) private String muscleGroup;
    @Column(nullable = false) private int priority;
    protected MusclePriority() {}
    public MusclePriority(FitnessProfile profile, String muscleGroup, int priority) {
        this.profile = profile; this.muscleGroup = muscleGroup; this.priority = priority;
    }
    public UUID getId() { return id; }
    public String getMuscleGroup() { return muscleGroup; }
    public int getPriority() { return priority; }
}
