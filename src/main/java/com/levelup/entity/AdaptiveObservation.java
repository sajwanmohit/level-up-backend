package com.levelup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "adaptive_observation")
public class AdaptiveObservation {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "programme_id")
    private TrainingProgramme programme;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id")
    private Exercise exercise;
    @Column(name = "observation_type", nullable = false, length = 32)
    private String observationType;
    @Column(name = "observation_value", precision = 12, scale = 4)
    private BigDecimal observationValue;
    @Column(name = "observation_text", length = 2000)
    private String observationText;
    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    protected AdaptiveObservation() {}

    public AdaptiveObservation(User user, TrainingProgramme programme, Exercise exercise,
                               String observationType, BigDecimal observationValue,
                               String observationText) {
        this.user = user;
        this.programme = programme;
        this.exercise = exercise;
        this.observationType = observationType;
        this.observationValue = observationValue;
        this.observationText = observationText;
        this.observedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getObservationType() { return observationType; }
    public BigDecimal getObservationValue() { return observationValue; }
    public String getObservationText() { return observationText; }
    public Instant getObservedAt() { return observedAt; }
}
