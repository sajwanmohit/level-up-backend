package com.levelup.service;
import com.levelup.dto.ScheduleDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.time.*;
import java.time.temporal.WeekFields;
import java.util.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @Transactional
public class ScheduleService {
    private final ScheduledWorkoutRepository schedules;
    private final TrainingProgrammeRepository programmes;
    private final ProgrammeWeekRepository weeks;
    private final ProgrammeDayRepository days;
    private final WorkoutRepository workouts;
    private final FitnessProfileRepository profiles;
    public ScheduleService(ScheduledWorkoutRepository schedules,TrainingProgrammeRepository programmes,
                           ProgrammeWeekRepository weeks,ProgrammeDayRepository days,WorkoutRepository workouts,
                           FitnessProfileRepository profiles){
        this.schedules=schedules;this.programmes=programmes;this.weeks=weeks;this.days=days;this.workouts=workouts;this.profiles=profiles;
    }
    @Transactional(readOnly=true)
    public List<ScheduleResponse> week(UUID userId,LocalDate date){
        if(date==null) date=LocalDate.now();
        LocalDate start=date.with(DayOfWeek.MONDAY);
        reconcile(userId,start);
        List<ScheduledWorkout> result=schedules.findByUserIdAndWeekStartOrderByOriginalDateAsc(userId,start);
        if(result.isEmpty()) result=ensureActiveWeekScheduled(userId,start);
        return result.stream().map(this::response).toList();
    }
    public ScheduleResponse start(UUID userId,UUID scheduleId){
        ScheduledWorkout schedule=schedule(userId,scheduleId); schedule.start(); return response(schedule);
    }
    public ScheduleResponse reschedule(UUID userId,UUID scheduleId,RescheduleRequest request){
        ScheduledWorkout schedule=schedule(userId,scheduleId);
        LocalDate target=request.date();
        if(target.isBefore(schedule.getWeekStart())||target.isAfter(schedule.getWeekStart().plusDays(6)))
            throw new IllegalArgumentException("Rescheduling is allowed only within the same training week");
        boolean suitable=schedules.findByUserIdAndWeekStartOrderByOriginalDateAsc(userId,schedule.getWeekStart()).stream()
                .noneMatch(s->Objects.equals(s.getRescheduledDate()!=null?s.getRescheduledDate():s.getOriginalDate(),target)
                        && s.getStatus()!=ScheduledWorkoutStatus.MISSED);
        if(!suitable) throw new IllegalArgumentException("Selected day is already scheduled");
        schedule.reschedule(target); return response(schedule);
    }
    public ScheduleResponse complete(UUID userId,UUID scheduleId,CompleteScheduleRequest request){
        ScheduledWorkout schedule=schedule(userId,scheduleId);
        Workout workout=workouts.findById(request.workoutId()).orElseThrow(() -> new ResourceNotFoundException("Workout",request.workoutId()));
        if(!workout.getUser().getId().equals(userId)) throw new AccessDeniedException("User does not own this workout");
        schedule.complete(workout); return response(schedule);
    }
    public ScheduleResponse miss(UUID userId,UUID scheduleId){
        ScheduledWorkout schedule=schedule(userId,scheduleId); schedule.miss(); return response(schedule);
    }
    @Transactional(readOnly=true)
    public AdherenceResponse adherence(UUID userId,LocalDate date){
        if(date==null) date=LocalDate.now();
        LocalDate start=date.with(DayOfWeek.MONDAY);
        reconcile(userId,start);
        List<ScheduledWorkout> all=schedules.findByUserIdAndWeekStartOrderByOriginalDateAsc(userId,start);
        long scheduled=all.stream().filter(s->s.getStatus()!=ScheduledWorkoutStatus.MISSED).count();
        long completed=all.stream().filter(s->s.getStatus()==ScheduledWorkoutStatus.COMPLETED).count();
        long missed=all.stream().filter(s->s.getStatus()==ScheduledWorkoutStatus.MISSED).count();
        long rescheduled=all.stream().filter(s->s.getStatus()==ScheduledWorkoutStatus.RESCHEDULED).count();
        long denominator=scheduled+missed;
        double percentage=denominator==0?0.0:(completed*100.0/denominator);
        return new AdherenceResponse(start,(int)scheduled+(int)missed,(int)completed,(int)missed,(int)rescheduled,percentage);
    }
    private void reconcile(UUID userId,LocalDate weekStart){
        schedules.findByUserIdAndWeekStartOrderByOriginalDateAsc(userId,weekStart).forEach(s->{
            if(s.getStatus()==ScheduledWorkoutStatus.SCHEDULED||s.getStatus()==ScheduledWorkoutStatus.IN_PROGRESS){
                LocalDate effective=s.getRescheduledDate()==null?s.getOriginalDate():s.getRescheduledDate();
                if(LocalDate.now().isAfter(effective)) s.miss();
            }
        });
    }
    private List<ScheduledWorkout> ensureActiveWeekScheduled(UUID userId,LocalDate weekStart){
        TrainingProgramme programme=programmes.findFirstByUserIdAndStatusOrderByVersionDesc(userId,ProgrammeStatus.ACTIVE).orElse(null);
        if(programme==null||programme.getStartDate()==null) return List.of();
        long weekNumber=java.time.temporal.ChronoUnit.WEEKS.between(programme.getStartDate().with(DayOfWeek.MONDAY),weekStart)+1;
        if(weekNumber<1||weekNumber>programme.getDurationWeeks()) return List.of();
        ProgrammeWeek week=weeks.findByProgrammeIdOrderByWeekNumberAsc(programme.getId()).stream()
                .filter(w->w.getWeekNumber()==weekNumber).findFirst().orElse(null);
        if(week==null)return List.of();
        User user=programme.getUser();
        String timezone=profiles.findByUserId(userId).map(FitnessProfile::getTimezone).orElse(ZoneId.systemDefault().getId());
        List<ScheduledWorkout> created=new ArrayList<>();
        for(ProgrammeDay day:days.findByWeekIdOrderByDayOfWeekAsc(week.getId())){
            LocalDate date=weekStart.plusDays(day.getDayOfWeek().getValue()-1);
            ScheduledWorkout schedule=new ScheduledWorkout(user,day,date,timezone,weekStart,day.getName(),day.getNotes());
            schedules.save(schedule);created.add(schedule);
        }
        return created;
    }
    private ScheduledWorkout schedule(UUID userId,UUID id){
        ScheduledWorkout schedule=schedules.findById(id).orElseThrow(() -> new ResourceNotFoundException("Scheduled workout",id));
        if(!schedule.getUser().getId().equals(userId)) throw new AccessDeniedException("User does not own this schedule");
        return schedule;
    }
    private ScheduleResponse response(ScheduledWorkout s){
        return new ScheduleResponse(s.getId(),s.getProgrammeDay()==null?null:s.getProgrammeDay().getId(),
                s.getPerformedWorkout()==null?null:s.getPerformedWorkout().getId(),s.getOriginalDate(),s.getRescheduledDate(),
                s.getStatus(),s.getTimezone(),s.getWeekStart(),s.getName(),s.getNotes());
    }
}
