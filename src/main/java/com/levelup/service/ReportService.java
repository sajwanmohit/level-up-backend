package com.levelup.service;

import com.levelup.analytics.OneRepMaxCalculator;
import com.levelup.dto.ReportDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class ReportService {
    private final WorkoutRepository workouts;
    private final ExerciseSessionRepository sessions;
    private final WorkoutSetRepository sets;
    private final PersonalRecordRepository records;
    private final ScheduledWorkoutRepository schedules;
    private final BodyWeightEntryRepository bodyWeights;
    private final OneRepMaxCalculator calculator;

    public ReportService(WorkoutRepository workouts,ExerciseSessionRepository sessions,WorkoutSetRepository sets,
                         PersonalRecordRepository records,ScheduledWorkoutRepository schedules,
                         BodyWeightEntryRepository bodyWeights,OneRepMaxCalculator calculator){
        this.workouts=workouts;this.sessions=sessions;this.sets=sets;this.records=records;
        this.schedules=schedules;this.bodyWeights=bodyWeights;this.calculator=calculator;
    }

    public WeeklyReport weekly(UUID userId,LocalDate date){
        LocalDate start=date==null?LocalDate.now().with(java.time.DayOfWeek.MONDAY):date.with(java.time.DayOfWeek.MONDAY);
        LocalDate end=start.plusDays(6);
        List<Workout> workoutsForWeek=workouts.findByUserIdAndWorkoutDateBetweenOrderByWorkoutDateDesc(userId,start,end);
        Aggregate aggregate=aggregate(workoutsForWeek);
        List<ScheduledWorkout> scheduled=schedules.findByUserIdAndOriginalDateBetweenOrderByOriginalDateAsc(userId,start,end);
        long completedSchedules=scheduled.stream().filter(s->s.getStatus()==ScheduledWorkoutStatus.COMPLETED).count();
        long denominator=scheduled.stream().filter(s->s.getStatus()!=ScheduledWorkoutStatus.MISSED
                || s.getStatus()==ScheduledWorkoutStatus.MISSED).distinct().count();
        double adherence=denominator==0?0:completedSchedules*100.0/denominator;
        int newPrs=(int)records.findByUserIdOrderByAchievedAtDesc(userId).stream()
                .filter(p->!p.getAchievedAt().isBefore(start.atStartOfDay(java.time.ZoneOffset.UTC).toInstant())
                        && p.getAchievedAt().isBefore(end.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant())).count();
        List<String> insights=new ArrayList<>();
        if(workoutsForWeek.isEmpty()) insights.add("No completed workout history in this week.");
        if(newPrs>0) insights.add(newPrs+" personal record"+(newPrs==1?"":"s")+" achieved.");
        if(aggregate.totalVolume().compareTo(BigDecimal.ZERO)>0) insights.add("Weekly working-set volume was calculated.");
        return new WeeklyReport(start,end,workoutsForWeek.size(),aggregate.totalVolume(),aggregate.muscleVolume,
                newPrs,adherence,insights);
    }

    public MonthlyReport monthly(UUID userId,LocalDate date){
        LocalDate start=(date==null?LocalDate.now():date).withDayOfMonth(1);
        LocalDate end=start.plusMonths(1).minusDays(1);
        List<Workout> monthWorkouts=workouts.findByUserIdAndWorkoutDateBetweenOrderByWorkoutDateDesc(userId,start,end);
        Aggregate aggregate=aggregate(monthWorkouts);
        int prs=(int)records.findByUserIdOrderByAchievedAtDesc(userId).stream()
                .filter(p->!p.getAchievedAt().isBefore(start.atStartOfDay(java.time.ZoneOffset.UTC).toInstant())
                        && p.getAchievedAt().isBefore(end.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant())).count();
        List<ScheduledWorkout> scheduled=schedules.findByUserIdAndOriginalDateBetweenOrderByOriginalDateAsc(userId,start,end);
        long completed=scheduled.stream().filter(s->s.getStatus()==ScheduledWorkoutStatus.COMPLETED).distinct().count();
        long total=scheduled.stream().distinct().count();
        double consistency=total==0?0:completed*100.0/total;
        List<BodyWeightEntry> weights=bodyWeights.findByUserIdAndEntryDateBetweenOrderByEntryDateAsc(userId,start,end);
        BigDecimal latest=weights.isEmpty()?null:weights.get(weights.size()-1).getWeight();
        String unit=weights.isEmpty()?null:weights.get(weights.size()-1).getUnit();
        List<String> trends=aggregate.muscleVolume.entrySet().stream()
                .map(e->e.getKey()+": "+e.getValue()+" working-set volume").limit(10).toList();
        return new MonthlyReport(start,end,monthWorkouts.size(),aggregate.totalVolume,prs,consistency,
                trends,(long)weights.size(),latest,unit);
    }

    public PerformanceClassification classification(UUID userId,UUID exerciseId){
        List<ExerciseSession> history=sessions.findByExerciseIdAndWorkoutUserIdOrderByWorkoutWorkoutDateAsc(exerciseId,userId);
        List<BigDecimal> sessionBest=new ArrayList<>();
        for(ExerciseSession session:history){
            BigDecimal best=null;
            for(WorkoutSet set:sets.findByExerciseSessionIdOrderBySetNumber(session.getId())){
                if(set.isWarmup())continue;
                BigDecimal e1rm=calculator.calculate(set.getWeight(),set.getReps());
                if(best==null||e1rm.compareTo(best)>0)best=e1rm;
            }
            if(best!=null)sessionBest.add(best);
        }
        if(sessionBest.size()<2)return new PerformanceClassification("INSUFFICIENT_DATA",sessionBest.isEmpty()?null:sessionBest.get(0),
                sessionBest.isEmpty()?null:sessionBest.get(sessionBest.size()-1),sessionBest.size());
        BigDecimal first=sessionBest.get(0),latest=sessionBest.get(sessionBest.size()-1);
        BigDecimal change=latest.subtract(first).divide(first,4,java.math.RoundingMode.HALF_UP);
        String classification;
        if(change.compareTo(new BigDecimal("0.05"))>=0)classification="PROGRESSING";
        else if(change.compareTo(new BigDecimal("-0.05"))<=0)classification="REGRESSING";
        else if(change.compareTo(new BigDecimal("0.01"))<=0&&change.compareTo(new BigDecimal("-0.01"))>=0)classification="POTENTIAL_PLATEAU";
        else classification="MAINTAINING";
        return new PerformanceClassification(classification,first,latest,sessionBest.size());
    }

    private Aggregate aggregate(List<Workout> workoutList){
        BigDecimal total=BigDecimal.ZERO;
        Map<String,BigDecimal> muscles=new TreeMap<>();
        for(Workout workout:workoutList){
            for(ExerciseSession session:sessions.findByWorkoutIdOrderByExerciseOrder(workout.getId())){
                String muscle=session.getExercise().getMuscleGroup()==null?"Unspecified":session.getExercise().getMuscleGroup();
                for(WorkoutSet set:sets.findByExerciseSessionIdOrderBySetNumber(session.getId())){
                    if(set.isWarmup())continue;
                    BigDecimal volume=set.getWeight().multiply(BigDecimal.valueOf(set.getReps()));
                    total=total.add(volume);
                    muscles.put(muscle,muscles.getOrDefault(muscle,BigDecimal.ZERO).add(volume));
                }
            }
        }
        return new Aggregate(total,muscles);
    }
    private record Aggregate(BigDecimal totalVolume,Map<String,BigDecimal> muscleVolume){}
}
