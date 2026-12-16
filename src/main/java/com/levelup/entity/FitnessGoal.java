package com.levelup.entity;

import jakarta.persistence.*;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "fitness_goal", uniqueConstraints = @UniqueConstraint(name = "uk_fitness_goal_profile_goal", columnNames = {"profile_id", "goal"}))
public class FitnessGoal {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "profile_id", nullable = false)
    private FitnessProfile profile;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private FitnessGoalType goal;
    @Column(nullable = false) private int priority;
    @Column(name = "is_primary", nullable = false) private boolean primary;
    protected FitnessGoal() {}
    public FitnessGoal(FitnessProfile profile, FitnessGoalType goal, int priority, boolean primary) {
        this.profile = profile; this.goal = goal; this.priority = priority; this.primary = primary;
    }
    public UUID getId() { return id; }
    public FitnessGoalType getGoal() { return goal; }
    public int getPriority() { return priority; }
    public boolean isPrimary() { return primary; }
}
