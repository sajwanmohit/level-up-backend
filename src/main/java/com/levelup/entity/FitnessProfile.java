package com.levelup.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "fitness_profile")
public class FitnessProfile {
    @Id @UuidGenerator private UUID id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;
    @Enumerated(EnumType.STRING) @Column(name = "primary_goal", nullable = false, length = 32)
    private FitnessGoalType primaryGoal = FitnessGoalType.GENERAL_FITNESS;
    @Enumerated(EnumType.STRING) @Column(name = "experience_level", nullable = false, length = 24)
    private ExperienceLevel experienceLevel = ExperienceLevel.BEGINNER;
    @Column(name = "age_years") private Integer ageYears;
    @Column(name = "height_cm", precision = 6, scale = 2) private BigDecimal heightCm;
    @Column(name = "years_training", nullable = false, precision = 4, scale = 1)
    private BigDecimal yearsTraining = BigDecimal.ZERO;
    @Column(name = "months_training", nullable = false) private int monthsTraining;
    @Column(name = "training_frequency", nullable = false) private int trainingFrequency = 3;
    @Column(name = "current_training_frequency") private Integer currentTrainingFrequency;
    @Column(name = "workout_duration_minutes", nullable = false) private int workoutDurationMinutes = 60;
    @Enumerated(EnumType.STRING) @Column(name = "gym_environment", nullable = false, length = 24)
    private GymEnvironment gymEnvironment = GymEnvironment.COMMERCIAL_GYM;
    @Column(nullable = false, length = 64) private String timezone = "Asia/Kolkata";
    @Column(name = "squat_familiarity", length = 24) private String squatFamiliarity;
    @Column(name = "bench_press_familiarity", length = 24) private String benchPressFamiliarity;
    @Column(name = "deadlift_familiarity", length = 24) private String deadliftFamiliarity;
    @Column(name = "overhead_press_familiarity", length = 24) private String overheadPressFamiliarity;
    @Column(name = "current_programme_status", length = 32) private String currentProgrammeStatus;
    @Column(name = "injury_or_movement_notes", length = 2000) private String injuryOrMovementNotes;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected FitnessProfile() {}

    public FitnessProfile(User user) {
        this.user = user;
    }

    @PrePersist void createTimestamps() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate void updateTimestamp() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public FitnessGoalType getPrimaryGoal() { return primaryGoal; }
    public ExperienceLevel getExperienceLevel() { return experienceLevel; }
    public Integer getAgeYears() { return ageYears; }
    public BigDecimal getHeightCm() { return heightCm; }
    public int getTrainingFrequency() { return trainingFrequency; }
    public int getWorkoutDurationMinutes() { return workoutDurationMinutes; }
    public GymEnvironment getGymEnvironment() { return gymEnvironment; }
    public String getTimezone() { return timezone; }
    public BigDecimal getYearsTraining() { return yearsTraining; }
    public int getMonthsTraining() { return monthsTraining; }
    public Integer getCurrentTrainingFrequency() { return currentTrainingFrequency; }
    public String getSquatFamiliarity() { return squatFamiliarity; }
    public String getBenchPressFamiliarity() { return benchPressFamiliarity; }
    public String getDeadliftFamiliarity() { return deadliftFamiliarity; }
    public String getOverheadPressFamiliarity() { return overheadPressFamiliarity; }
    public String getCurrentProgrammeStatus() { return currentProgrammeStatus; }
    public String getInjuryOrMovementNotes() { return injuryOrMovementNotes; }

    public void update(FitnessGoalType primaryGoal, ExperienceLevel experienceLevel, Integer ageYears,
                       BigDecimal heightCm, BigDecimal yearsTraining,
                       int monthsTraining, int trainingFrequency, Integer currentTrainingFrequency,
                       int workoutDurationMinutes, GymEnvironment gymEnvironment, String timezone,
                       String squatFamiliarity, String benchPressFamiliarity, String deadliftFamiliarity,
                       String overheadPressFamiliarity, String currentProgrammeStatus, String injuryOrMovementNotes) {
        this.primaryGoal = primaryGoal; this.experienceLevel = experienceLevel;
        this.ageYears = ageYears; this.heightCm = heightCm;
        this.yearsTraining = yearsTraining; this.monthsTraining = monthsTraining;
        this.trainingFrequency = trainingFrequency; this.currentTrainingFrequency = currentTrainingFrequency;
        this.workoutDurationMinutes = workoutDurationMinutes; this.gymEnvironment = gymEnvironment;
        this.timezone = timezone; this.squatFamiliarity = squatFamiliarity;
        this.benchPressFamiliarity = benchPressFamiliarity; this.deadliftFamiliarity = deadliftFamiliarity;
        this.overheadPressFamiliarity = overheadPressFamiliarity;
        this.currentProgrammeStatus = currentProgrammeStatus; this.injuryOrMovementNotes = injuryOrMovementNotes;
    }
}
