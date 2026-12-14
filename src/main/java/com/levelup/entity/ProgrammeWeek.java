package com.levelup.entity;
import jakarta.persistence.*;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
@Entity @Table(name="programme_week")
public class ProgrammeWeek {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="programme_id",nullable=false) private TrainingProgramme programme;
    @Column(name="week_number",nullable=false) private int weekNumber;
    @Column(length=80) private String phase;
    protected ProgrammeWeek(){}
    public ProgrammeWeek(TrainingProgramme programme,int weekNumber,String phase){this.programme=programme;this.weekNumber=weekNumber;this.phase=phase;}
    public UUID getId(){return id;} public TrainingProgramme getProgramme(){return programme;} public int getWeekNumber(){return weekNumber;} public String getPhase(){return phase;}
}
