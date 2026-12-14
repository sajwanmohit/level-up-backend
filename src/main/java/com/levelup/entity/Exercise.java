package com.levelup.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "exercise", indexes = @Index(name = "idx_exercise_name", columnList = "name"))
public class Exercise {
    @Id @UuidGenerator private UUID id;
    @Column(nullable = false, unique = true, length = 120) private String name;
    @Column(length = 1000) private String description;
    @Column(name = "muscle_group", length = 80) private String muscleGroup;
    @Column(length = 80) private String equipment;
    @Column(name = "movement_type", length = 40) private String movementType;
    @Column(name = "is_compound", nullable = false) private boolean compound;
    @Column(name = "secondary_muscle_groups", length = 500) private String secondaryMuscleGroups;
    @Column(name = "movement_pattern", length = 40) private String movementPattern;
    @Column(length = 24) private String difficulty;
    @Column(name = "execution_instructions", length = 4000) private String executionInstructions;
    @Column(name = "media_provider", length = 80) private String mediaProvider;
    @Column(name = "media_reference", length = 500) private String mediaReference;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    protected Exercise() {}
    public Exercise(String name, String description, String muscleGroup, String equipment, String movementType, boolean compound) {
        this.name = name; this.description = description; this.muscleGroup = muscleGroup;
        this.equipment = equipment; this.movementType = movementType; this.compound = compound;
    }
    public void update(String name, String description, String muscleGroup, String equipment, String movementType,
                       boolean compound, String secondaryMuscleGroups, String movementPattern, String difficulty,
                       String executionInstructions, String mediaProvider, String mediaReference) {
        this.name = name; this.description = description; this.muscleGroup = muscleGroup;
        this.equipment = equipment; this.movementType = movementType; this.compound = compound;
        this.secondaryMuscleGroups = secondaryMuscleGroups; this.movementPattern = movementPattern;
        this.difficulty = difficulty; this.executionInstructions = executionInstructions;
        this.mediaProvider = mediaProvider; this.mediaReference = mediaReference;
    }
    @PrePersist void createTimestamps() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate void updateTimestamp() { updatedAt = Instant.now(); }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getMuscleGroup() { return muscleGroup; }
    public String getEquipment() { return equipment; }
    public String getMovementType() { return movementType; }
    public boolean isCompound() { return compound; }
    public String getSecondaryMuscleGroups() { return secondaryMuscleGroups; }
    public String getMovementPattern() { return movementPattern; }
    public String getDifficulty() { return difficulty; }
    public String getExecutionInstructions() { return executionInstructions; }
    public String getMediaProvider() { return mediaProvider; }
    public String getMediaReference() { return mediaReference; }
}
