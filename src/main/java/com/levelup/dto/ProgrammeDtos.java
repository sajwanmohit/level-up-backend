package com.levelup.dto;

import com.levelup.entity.ProgrammeStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ProgrammeDtos {
    private ProgrammeDtos() {}
    public record GenerateRequest(
            @Min(8) @Max(12) int durationWeeks,
            LocalDate startDate,
            @Size(max=160) String name,
            @Size(max=2000) String changeRationale) {}
    public record ExercisePrescription(UUID id,UUID exerciseId,String exerciseName,int exerciseOrder,
                                       int targetSets,int targetRepsMin,int targetRepsMax,int restSeconds,
                                       BigDecimal targetRpe,BigDecimal targetRir,String progressionTarget){}
    public record ProgrammeDayResponse(UUID id,String dayOfWeek,String name,String notes,List<ExercisePrescription> exercises){}
    public record ProgrammeWeekResponse(UUID id,int weekNumber,String phase,List<ProgrammeDayResponse> days){}
    public record ProgrammeResponse(UUID id,String name,ProgrammeStatus status,int version,LocalDate startDate,
                                    LocalDate endDate,int durationWeeks,String generationInputs,
                                    String changeRationale,List<ProgrammeWeekResponse> weeks){}
}
