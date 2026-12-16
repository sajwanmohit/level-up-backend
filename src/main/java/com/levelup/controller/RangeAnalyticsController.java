package com.levelup.controller;

import com.levelup.analytics.RangeAnalyticsService;
import com.levelup.config.AuthenticatedUser;
import com.levelup.dto.AnalyticsDtos.NutritionAnalytics;
import com.levelup.dto.AnalyticsDtos.WorkoutAnalytics;
import java.time.LocalDate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
public class RangeAnalyticsController {
    private final RangeAnalyticsService analytics;

    public RangeAnalyticsController(RangeAnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/workouts")
    public WorkoutAnalytics workouts(@RequestParam(required = false) LocalDate from,
                                     @RequestParam(required = false) LocalDate to,
                                     @RequestParam(defaultValue = "DAILY") String interval,
                                     @AuthenticationPrincipal Jwt jwt) {
        LocalDate[] range = resolveRange(from, to);
        return analytics.workouts(AuthenticatedUser.id(jwt), range[0], range[1], interval);
    }

    @GetMapping("/nutrition")
    public NutritionAnalytics nutrition(@RequestParam(required = false) LocalDate from,
                                        @RequestParam(required = false) LocalDate to,
                                        @AuthenticationPrincipal Jwt jwt) {
        LocalDate[] range = resolveRange(from, to);
        return analytics.nutrition(AuthenticatedUser.id(jwt), range[0], range[1]);
    }

    private LocalDate[] resolveRange(LocalDate from, LocalDate to) {
        if ((from == null) != (to == null))
            throw new IllegalArgumentException("Provide both from and to date range values");
        LocalDate end = to == null ? LocalDate.now() : to;
        return new LocalDate[]{from == null ? end.minusDays(29) : from, end};
    }
}
