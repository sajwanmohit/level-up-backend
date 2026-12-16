package com.levelup.dto;

import com.levelup.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

public final class ProfileDtos {
    private ProfileDtos() {}

    public record GoalRequest(@NotNull FitnessGoalType goal, @Min(1) int priority, boolean primary) {}

    public record MusclePriorityRequest(@NotBlank @Size(max=80) String muscleGroup, @Min(1) @Max(5) int priority) {}

    public record RestrictionRequest(UUID exerciseId, @Size(max=1000) String restrictionText) {
        @AssertTrue(message="Provide either an exerciseId or restrictionText")
        public boolean isValid() { return exerciseId != null || (restrictionText != null && !restrictionText.isBlank()); }
    }

    public record ProfileRequest(
            @NotNull FitnessGoalType primaryGoal,
            @NotNull ExperienceLevel experienceLevel,
            @Min(13) @Max(120) Integer ageYears,
            @DecimalMin("50.0") @DecimalMax("300.0") @Digits(integer=3,fraction=2) BigDecimal heightCm,
            @DecimalMin("0.0") @Digits(integer=3,fraction=1) BigDecimal yearsTraining,
            @Min(0) int monthsTraining,
            @Min(2) @Max(6) int trainingFrequency,
            @Min(2) @Max(7) Integer currentTrainingFrequency,
            @Min(15) @Max(300) int workoutDurationMinutes,
            @NotNull GymEnvironment gymEnvironment,
            @NotBlank @Size(max=64) String timezone,
            @Size(max=24) String squatFamiliarity,
            @Size(max=24) String benchPressFamiliarity,
            @Size(max=24) String deadliftFamiliarity,
            @Size(max=24) String overheadPressFamiliarity,
            @Size(max=32) String currentProgrammeStatus,
            @Size(max=2000) String injuryOrMovementNotes,
            @NotEmpty List<DayOfWeek> preferredTrainingDays,
            @NotNull List<@Size(max=80) String> equipment,
            @NotNull List<GoalRequest> secondaryGoals,
            @NotNull List<MusclePriorityRequest> musclePriorities,
            @NotNull List<RestrictionRequest> restrictions) {}

    public record ProfileResponse(
            UUID id, UUID userId, FitnessGoalType primaryGoal, ExperienceLevel experienceLevel,
            Integer ageYears, BigDecimal heightCm,
            BigDecimal yearsTraining, int monthsTraining, int trainingFrequency,
            Integer currentTrainingFrequency, int workoutDurationMinutes, GymEnvironment gymEnvironment,
            String timezone, String squatFamiliarity, String benchPressFamiliarity,
            String deadliftFamiliarity, String overheadPressFamiliarity, String currentProgrammeStatus,
            String injuryOrMovementNotes, List<DayOfWeek> preferredTrainingDays,
            List<String> equipment, List<GoalRequest> secondaryGoals,
            List<MusclePriorityRequest> musclePriorities, List<RestrictionResponse> restrictions) {}

    public record RestrictionResponse(UUID id, UUID exerciseId, String exerciseName, String restrictionText) {}
}
