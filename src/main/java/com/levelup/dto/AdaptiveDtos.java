package com.levelup.dto;

import com.levelup.entity.ProgrammeModificationStatus;
import java.time.Instant;
import java.util.UUID;

public final class AdaptiveDtos {
    private AdaptiveDtos() {}

    public record AnalysisResponse(
            boolean changeRecommended,
            String changeType,
            String rationale,
            String proposedChanges,
            boolean requiresApproval,
            UUID modificationId) {}

    public record ModificationResponse(
            UUID id,
            UUID programmeId,
            ProgrammeModificationStatus status,
            String changeType,
            String rationale,
            String proposedChanges,
            boolean requiresApproval,
            Instant createdAt,
            Instant resolvedAt) {}

    public record CoachingExplanation(
            String summary,
            String scope,
            boolean authoritativeCalculations) {}
}
