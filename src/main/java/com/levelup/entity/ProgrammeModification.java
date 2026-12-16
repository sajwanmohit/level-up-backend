package com.levelup.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "programme_modification")
public class ProgrammeModification {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "programme_id", nullable = false)
    private TrainingProgramme programme;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private ProgrammeModificationStatus status;
    @Column(name = "change_type", nullable = false, length = 32)
    private String changeType;
    @Column(nullable = false, length = 2000)
    private String rationale;
    @Column(name = "proposed_changes", nullable = false, columnDefinition = "text")
    private String proposedChanges;
    @Column(name = "requires_approval", nullable = false)
    private boolean requiresApproval;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected ProgrammeModification() {}

    public ProgrammeModification(User user, TrainingProgramme programme, String changeType,
                                 String rationale, String proposedChanges, boolean requiresApproval) {
        this.user = user;
        this.programme = programme;
        this.status = requiresApproval ? ProgrammeModificationStatus.PENDING : ProgrammeModificationStatus.APPLIED;
        this.changeType = changeType;
        this.rationale = rationale;
        this.proposedChanges = proposedChanges;
        this.requiresApproval = requiresApproval;
        if (!requiresApproval) resolvedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public TrainingProgramme getProgramme() { return programme; }
    public ProgrammeModificationStatus getStatus() { return status; }
    public String getChangeType() { return changeType; }
    public String getRationale() { return rationale; }
    public String getProposedChanges() { return proposedChanges; }
    public boolean isRequiresApproval() { return requiresApproval; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getResolvedAt() { return resolvedAt; }

    public void approve() {
        if (status != ProgrammeModificationStatus.PENDING)
            throw new IllegalArgumentException("Only pending modifications can be approved");
        status = ProgrammeModificationStatus.APPROVED;
        resolvedAt = Instant.now();
    }

    public void reject() {
        if (status != ProgrammeModificationStatus.PENDING)
            throw new IllegalArgumentException("Only pending modifications can be rejected");
        status = ProgrammeModificationStatus.REJECTED;
        resolvedAt = Instant.now();
    }

    public void apply() {
        if (status != ProgrammeModificationStatus.APPROVED && status != ProgrammeModificationStatus.APPLIED)
            throw new IllegalArgumentException("Modification must be approved or automatic");
        status = ProgrammeModificationStatus.APPLIED;
        resolvedAt = Instant.now();
    }
}
