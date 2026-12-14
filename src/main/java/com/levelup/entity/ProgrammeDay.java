package com.levelup.entity;
import jakarta.persistence.*;
import java.time.DayOfWeek;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
@Entity @Table(name="programme_day")
public class ProgrammeDay {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="programme_week_id",nullable=false) private ProgrammeWeek week;
    @Enumerated(EnumType.STRING) @Column(name="day_of_week",nullable=false,length=9) private DayOfWeek dayOfWeek;
    @Column(length=160) private String name;
    @Column(length=2000) private String notes;
    protected ProgrammeDay(){}
    public ProgrammeDay(ProgrammeWeek week,DayOfWeek dayOfWeek,String name,String notes){this.week=week;this.dayOfWeek=dayOfWeek;this.name=name;this.notes=notes;}
    public UUID getId(){return id;} public ProgrammeWeek getWeek(){return week;} public DayOfWeek getDayOfWeek(){return dayOfWeek;}
    public String getName(){return name;} public String getNotes(){return notes;}
}
