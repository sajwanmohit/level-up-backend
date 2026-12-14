package com.levelup.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
@Entity @Table(name="programme_exercise")
public class ProgrammeExercise {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="programme_day_id",nullable=false) private ProgrammeDay programmeDay;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="exercise_id",nullable=false) private Exercise exercise;
    @Column(name="exercise_order",nullable=false) private int exerciseOrder;
    @Column(name="target_sets",nullable=false) private int targetSets;
    @Column(name="target_reps_min",nullable=false) private int targetRepsMin;
    @Column(name="target_reps_max",nullable=false) private int targetRepsMax;
    @Column(name="rest_seconds",nullable=false) private int restSeconds;
    @Column(name="target_rpe",precision=4,scale=2) private BigDecimal targetRpe;
    @Column(name="target_rir",precision=4,scale=2) private BigDecimal targetRir;
    @Column(name="progression_target",length=2000) private String progressionTarget;
    protected ProgrammeExercise(){}
    public ProgrammeExercise(ProgrammeDay day,Exercise exercise,int order,int sets,int repsMin,int repsMax,int rest,
                             BigDecimal rpe,BigDecimal rir,String progression){this.programmeDay=day;this.exercise=exercise;
        this.exerciseOrder=order;this.targetSets=sets;this.targetRepsMin=repsMin;this.targetRepsMax=repsMax;
        this.restSeconds=rest;this.targetRpe=rpe;this.targetRir=rir;this.progressionTarget=progression;}
    public UUID getId(){return id;} public ProgrammeDay getProgrammeDay(){return programmeDay;} public Exercise getExercise(){return exercise;}
    public int getExerciseOrder(){return exerciseOrder;} public int getTargetSets(){return targetSets;}
    public int getTargetRepsMin(){return targetRepsMin;} public int getTargetRepsMax(){return targetRepsMax;}
    public int getRestSeconds(){return restSeconds;} public BigDecimal getTargetRpe(){return targetRpe;}
    public BigDecimal getTargetRir(){return targetRir;} public String getProgressionTarget(){return progressionTarget;}
    public void applyMinorProgression(int additionalReps) {
        if (targetRepsMax >= 15) return;
        targetRepsMax = Math.min(15, targetRepsMax + additionalReps);
        if (targetRepsMin < targetRepsMax) targetRepsMin = Math.min(targetRepsMin + additionalReps, targetRepsMax);
        progressionTarget = "Adaptive rule: add " + additionalReps + " repetition(s) within the target range.";
    }
    public void applyVolumeReduction() {
        targetSets = Math.max(2, (int) Math.floor(targetSets * 0.8));
        progressionTarget = "Adaptive rule: reduced volume by 20% pending successful adherence.";
    }
}
