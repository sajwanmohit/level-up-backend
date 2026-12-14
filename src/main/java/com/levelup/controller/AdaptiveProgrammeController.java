package com.levelup.controller;

import com.levelup.coaching.CoachingExplanationPort;
import com.levelup.config.AuthenticatedUser;
import com.levelup.dto.AdaptiveDtos.*;
import com.levelup.service.AdaptiveProgrammeService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/programmes")
public class AdaptiveProgrammeController {
    private final AdaptiveProgrammeService adaptive;
    private final CoachingExplanationPort coaching;

    public AdaptiveProgrammeController(AdaptiveProgrammeService adaptive,
                                       CoachingExplanationPort coaching) {
        this.adaptive=adaptive;
        this.coaching=coaching;
    }

    @PostMapping("/adaptive/analyze")
    public AnalysisResponse analyze(@AuthenticationPrincipal Jwt jwt) {
        return adaptive.analyze(AuthenticatedUser.id(jwt));
    }

    @GetMapping("/modifications")
    public List<ModificationResponse> history(@AuthenticationPrincipal Jwt jwt) {
        return adaptive.history(AuthenticatedUser.id(jwt));
    }

    @GetMapping("/modifications/pending")
    public List<ModificationResponse> pending(@AuthenticationPrincipal Jwt jwt) {
        return adaptive.pending(AuthenticatedUser.id(jwt));
    }

    @PostMapping("/modifications/{id}/approve")
    public ModificationResponse approve(@PathVariable UUID id,
                                        @AuthenticationPrincipal Jwt jwt) {
        return adaptive.approve(AuthenticatedUser.id(jwt), id);
    }

    @PostMapping("/modifications/{id}/reject")
    public ModificationResponse reject(@PathVariable UUID id,
                                       @AuthenticationPrincipal Jwt jwt) {
        return adaptive.reject(AuthenticatedUser.id(jwt), id);
    }

    @GetMapping("/coaching/explanation")
    public CoachingExplanation explanation(@RequestParam(required=false) String reason,
                                           @AuthenticationPrincipal Jwt jwt) {
        return coaching.explain(AuthenticatedUser.id(jwt), reason);
    }
}
