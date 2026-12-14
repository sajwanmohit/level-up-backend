package com.levelup.dto;
import com.levelup.entity.ScheduledWorkoutStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.UUID;
public final class ScheduleDtos {
    private ScheduleDtos(){}
    public record ScheduleResponse(UUID id,UUID programmeDayId,UUID performedWorkoutId,LocalDate originalDate,
                                   LocalDate rescheduledDate,ScheduledWorkoutStatus status,String timezone,
                                   LocalDate weekStart,String name,String notes){}
    public record RescheduleRequest(@NotNull LocalDate date){}
    public record AdherenceResponse(LocalDate weekStart,int scheduled,int completed,int missed,
                                    int rescheduled,double adherencePercentage){}
    public record CompleteScheduleRequest(UUID workoutId){}
}
