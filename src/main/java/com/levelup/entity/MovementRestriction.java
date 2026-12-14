package com.levelup.entity;

import jakarta.persistence.*;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "movement_restriction")
public class MovementRestriction {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "profile_id", nullable = false)
    private FitnessProfile profile;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "exercise_id")
    private Exercise exercise;
    @Column(name = "restriction_text", length = 1000) private String restrictionText;
    protected MovementRestriction() {}
    public MovementRestriction(FitnessProfile profile, Exercise exercise, String restrictionText) {
        this.profile = profile; this.exercise = exercise; this.restrictionText = restrictionText;
    }
    public UUID getId() { return id; }
    public Exercise getExercise() { return exercise; }
    public String getRestrictionText() { return restrictionText; }
}
