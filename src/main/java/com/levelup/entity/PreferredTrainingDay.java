package com.levelup.entity;

import jakarta.persistence.*;
import java.time.DayOfWeek;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "preferred_training_day")
public class PreferredTrainingDay {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "profile_id", nullable = false)
    private FitnessProfile profile;
    @Enumerated(EnumType.STRING) @Column(name = "day_of_week", nullable = false, length = 9)
    private DayOfWeek dayOfWeek;
    protected PreferredTrainingDay() {}
    public PreferredTrainingDay(FitnessProfile profile, DayOfWeek dayOfWeek) { this.profile = profile; this.dayOfWeek = dayOfWeek; }
    public UUID getId() { return id; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
}
