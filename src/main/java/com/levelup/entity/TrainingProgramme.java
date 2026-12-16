package com.levelup.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "training_programme")
public class TrainingProgramme {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Column(nullable = false, length = 160) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private ProgrammeStatus status;
    @Column(nullable = false) private int version;
    @Column(name = "start_date") private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
    @Column(name = "duration_weeks", nullable = false) private int durationWeeks;
    @Column(name = "generation_inputs", nullable = false, columnDefinition = "text") private String generationInputs;
    @Column(name = "change_rationale", length = 2000) private String changeRationale;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_programme_id")
    private TrainingProgramme parentProgramme;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    protected TrainingProgramme() {}
    public TrainingProgramme(User user, String name, ProgrammeStatus status, int version, LocalDate startDate,
                             LocalDate endDate, int durationWeeks, String generationInputs, String changeRationale,
                             TrainingProgramme parentProgramme) {
        this.user=user; this.name=name; this.status=status; this.version=version; this.startDate=startDate;
        this.endDate=endDate; this.durationWeeks=durationWeeks; this.generationInputs=generationInputs;
        this.changeRationale=changeRationale; this.parentProgramme=parentProgramme;
    }
    @PrePersist void createTimestamps() { createdAt=updatedAt=Instant.now(); }
    @PreUpdate void updateTimestamp() { updatedAt=Instant.now(); }
    public UUID getId(){return id;} public User getUser(){return user;} public String getName(){return name;}
    public ProgrammeStatus getStatus(){return status;} public int getVersion(){return version;}
    public LocalDate getStartDate(){return startDate;} public LocalDate getEndDate(){return endDate;}
    public int getDurationWeeks(){return durationWeeks;} public String getGenerationInputs(){return generationInputs;}
    public String getChangeRationale(){return changeRationale;} public TrainingProgramme getParentProgramme(){return parentProgramme;}
    public void activate(LocalDate startDate) {
        if (status != ProgrammeStatus.DRAFT) throw new IllegalArgumentException("Only draft programmes can be activated");
        this.status=ProgrammeStatus.ACTIVE; this.startDate=startDate; this.endDate=startDate.plusWeeks(durationWeeks);
    }
    public void complete(){ this.status=ProgrammeStatus.COMPLETED; }
    public void replace(){ this.status=ProgrammeStatus.REPLACED; }
}
