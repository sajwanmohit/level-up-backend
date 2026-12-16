package com.levelup.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
@Entity @Table(name="scheduled_workout")
public class ScheduledWorkout {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="programme_day_id") private ProgrammeDay programmeDay;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="performed_workout_id") private Workout performedWorkout;
    @Column(name="original_date",nullable=false) private LocalDate originalDate;
    @Column(name="rescheduled_date") private LocalDate rescheduledDate;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) private ScheduledWorkoutStatus status;
    @Column(nullable=false,length=64) private String timezone;
    @Column(name="week_start",nullable=false) private LocalDate weekStart;
    @Column(length=160) private String name;
    @Column(length=2000) private String notes;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected ScheduledWorkout(){}
    public ScheduledWorkout(User user,ProgrammeDay day,LocalDate originalDate,String timezone,LocalDate weekStart,String name,String notes){
        this.user=user;this.programmeDay=day;this.originalDate=originalDate;this.status=ScheduledWorkoutStatus.SCHEDULED;
        this.timezone=timezone;this.weekStart=weekStart;this.name=name;this.notes=notes;
    }
    @PrePersist void createTimestamps(){createdAt=updatedAt=Instant.now();}
    @PreUpdate void updateTimestamp(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public User getUser(){return user;} public ProgrammeDay getProgrammeDay(){return programmeDay;}
    public Workout getPerformedWorkout(){return performedWorkout;} public LocalDate getOriginalDate(){return originalDate;}
    public LocalDate getRescheduledDate(){return rescheduledDate;} public ScheduledWorkoutStatus getStatus(){return status;}
    public String getTimezone(){return timezone;} public LocalDate getWeekStart(){return weekStart;}
    public String getName(){return name;} public String getNotes(){return notes;}
    public void start(){if(status==ScheduledWorkoutStatus.COMPLETED)throw new IllegalArgumentException("Completed workout cannot restart");status=ScheduledWorkoutStatus.IN_PROGRESS;}
    public void complete(Workout workout){this.performedWorkout=workout;this.status=ScheduledWorkoutStatus.COMPLETED;}
    public void reschedule(LocalDate date){this.rescheduledDate=date;this.status=ScheduledWorkoutStatus.RESCHEDULED;}
    public void miss(){this.status=ScheduledWorkoutStatus.MISSED;}
}
