package com.levelup.coaching;

import com.levelup.dto.AdaptiveDtos.CoachingExplanation;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class DeterministicCoachingExplanationService implements CoachingExplanationPort {
    @Override
    public CoachingExplanation explain(UUID userId, String reason) {
        String safeReason=reason==null||reason.isBlank()
                ? "No specific programme change is currently explained."
                : reason.trim();
        return new CoachingExplanation(
                safeReason,
                "This summary describes deterministic application analytics only.",
                true);
    }
}
