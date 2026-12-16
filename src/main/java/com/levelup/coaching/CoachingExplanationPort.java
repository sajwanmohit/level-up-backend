package com.levelup.coaching;

import com.levelup.dto.AdaptiveDtos.CoachingExplanation;
import java.util.UUID;

public interface CoachingExplanationPort {
    CoachingExplanation explain(UUID userId, String reason);
}
