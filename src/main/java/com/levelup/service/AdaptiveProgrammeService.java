package com.levelup.service;

import com.levelup.dto.AdaptiveDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdaptiveProgrammeService {
    private final TrainingProgrammeRepository programmes;
    private final ScheduledWorkoutRepository schedules;
    private final WorkoutRepository workouts;
    private final ProgrammeModificationRepository modifications;
    private final AdaptiveObservationRepository observations;
    private final ProgrammeWeekRepository weeks;
    private final ProgrammeDayRepository days;
    private final ProgrammeExerciseRepository exercises;

    public AdaptiveProgrammeService(TrainingProgrammeRepository programmes,
                                    ScheduledWorkoutRepository schedules,
                                    WorkoutRepository workouts,
                                    ProgrammeModificationRepository modifications,
                                    AdaptiveObservationRepository observations,
                                    ProgrammeWeekRepository weeks,
                                    ProgrammeDayRepository days,
                                    ProgrammeExerciseRepository exercises) {
        this.programmes=programmes; this.schedules=schedules; this.workouts=workouts;
        this.modifications=modifications; this.observations=observations;
        this.weeks=weeks; this.days=days; this.exercises=exercises;
    }

    public AnalysisResponse analyze(UUID userId) {
        TrainingProgramme programme=programmes.findFirstByUserIdAndStatusOrderByVersionDesc(
                userId, ProgrammeStatus.ACTIVE).orElseThrow(() ->
                new ResourceNotFoundException("Active programme", userId));

        LocalDate weekStart=LocalDate.now().with(DayOfWeek.MONDAY);
        List<ScheduledWorkout> scheduled=schedules.findByUserIdAndWeekStartOrderByOriginalDateAsc(
                userId, weekStart);
        long completed=scheduled.stream()
                .filter(s -> s.getStatus()==ScheduledWorkoutStatus.COMPLETED).count();
        long missed=scheduled.stream()
                .filter(s -> s.getStatus()==ScheduledWorkoutStatus.MISSED).count();
        long denominator=scheduled.size();
        double adherence=denominator==0?0.0:(completed*100.0/denominator);

        observations.save(new AdaptiveObservation(programme.getUser(), programme, null,
                "WEEKLY_ADHERENCE", java.math.BigDecimal.valueOf(adherence),
                completed+" completed, "+missed+" missed"));

        if (denominator>=2 && missed>=2 && completed==0) {
            String rationale="Adherence is insufficient to continue the current loading pattern.";
            String changes="{\"action\":\"REDUCE_VOLUME\",\"volumeMultiplier\":0.8,\"requiresApproval\":true}";
            ProgrammeModification modification=new ProgrammeModification(
                    programme.getUser(), programme, "SIGNIFICANT_REDUCTION",
                    rationale, changes, true);
            modification=modifications.save(modification);
            return new AnalysisResponse(true,"SIGNIFICANT_REDUCTION",rationale,
                    changes,true,modification.getId());
        }

        if (denominator>=2 && adherence>=75.0) {
            int changed=0;
            List<ProgrammeWeek> programmeWeeks=weeks.findByProgrammeIdOrderByWeekNumberAsc(programme.getId());
            ProgrammeWeek latest=programmeWeeks.isEmpty()?null:programmeWeeks.get(programmeWeeks.size()-1);
            if (latest!=null) {
                for (ProgrammeDay day:days.findByWeekIdOrderByDayOfWeekAsc(latest.getId())) {
                    for (ProgrammeExercise exercise:exercises.findByProgrammeDayIdOrderByExerciseOrderAsc(day.getId())) {
                        int oldMax=exercise.getTargetRepsMax();
                        exercise.applyMinorProgression(1);
                        if (exercise.getTargetRepsMax()>oldMax) changed++;
                    }
                }
            }
            String changes="{\"action\":\"MINOR_REPETITION_PROGRESSION\",\"additionalReps\":1,\"changedExercises\":"+changed+"}";
            ProgrammeModification modification=new ProgrammeModification(
                    programme.getUser(), programme, "MINOR_PROGRESSION",
                    "Adherence meets the predefined progression threshold.", changes, false);
            modification=modifications.save(modification);
            return new AnalysisResponse(changed>0,"MINOR_PROGRESSION",
                    "Adherence meets the predefined progression threshold.",
                    changes,false,modification.getId());
        }

        return new AnalysisResponse(false,"NO_CHANGE",
                "Insufficient observations or adherence for a predefined change.",
                "{\"action\":\"NONE\"}",false,null);
    }

    public java.util.List<ModificationResponse> pending(UUID userId) {
        return modifications.findByUserIdAndStatusOrderByCreatedAtDesc(
                        userId, ProgrammeModificationStatus.PENDING)
                .stream().map(this::response).toList();
    }

    public java.util.List<ModificationResponse> history(UUID userId) {
        return modifications.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::response).toList();
    }

    public ModificationResponse approve(UUID userId, UUID modificationId) {
        ProgrammeModification modification=modification(userId, modificationId);
        modification.approve();
        if ("SIGNIFICANT_REDUCTION".equals(modification.getChangeType())) {
            java.util.List<ProgrammeWeek> programmeWeeks=weeks.findByProgrammeIdOrderByWeekNumberAsc(
                    modification.getProgramme().getId());
            ProgrammeWeek latest=programmeWeeks.isEmpty()?null:programmeWeeks.get(programmeWeeks.size()-1);
            if (latest!=null) {
                for (ProgrammeDay day:days.findByWeekIdOrderByDayOfWeekAsc(latest.getId())) {
                    for (ProgrammeExercise exercise:exercises.findByProgrammeDayIdOrderByExerciseOrderAsc(day.getId()))
                        exercise.applyVolumeReduction();
                }
            }
        }
        modification.apply();
        return response(modification);
    }

    public ModificationResponse reject(UUID userId, UUID modificationId) {
        ProgrammeModification modification=modification(userId, modificationId);
        modification.reject();
        return response(modification);
    }

    private ProgrammeModification modification(UUID userId, UUID id) {
        ProgrammeModification modification=modifications.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Programme modification", id));
        if (!modification.getUser().getId().equals(userId))
            throw new AccessDeniedException("User does not own this modification");
        return modification;
    }

    private ModificationResponse response(ProgrammeModification modification) {
        return new ModificationResponse(
                modification.getId(),
                modification.getProgramme().getId(),
                modification.getStatus(),
                modification.getChangeType(),
                modification.getRationale(),
                modification.getProposedChanges(),
                modification.isRequiresApproval(),
                modification.getCreatedAt(),
                modification.getResolvedAt());
    }
}
