package com.levelup.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

public final class ExerciseCatalogDtos {
    private ExerciseCatalogDtos() {}
    public record ExerciseUpdateRequest(
            @NotBlank @Size(max=120) String name,
            @Size(max=1000) String description,
            @Size(max=80) String muscleGroup,
            @Size(max=500) String secondaryMuscleGroups,
            @Size(max=80) String equipment,
            @Size(max=40) String movementType,
            @Size(max=40) String movementPattern,
            @Size(max=24) String difficulty,
            @Size(max=4000) String executionInstructions,
            @Size(max=80) String mediaProvider,
            @Size(max=500) String mediaReference,
            boolean compound) {}
    public record ExerciseDetailResponse(UUID id,String name,String description,String muscleGroup,
                                         String secondaryMuscleGroups,String equipment,String movementType,
                                         String movementPattern,String difficulty,boolean compound,
                                         String executionInstructions,String mediaProvider,String mediaReference) {}
}
