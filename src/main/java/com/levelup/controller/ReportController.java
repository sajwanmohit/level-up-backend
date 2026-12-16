package com.levelup.controller;
import com.levelup.dto.ReportDtos.*;
import com.levelup.config.AuthenticatedUser;
import com.levelup.service.ReportService;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/analytics")
public class ReportController {
    private final ReportService reports;
    public ReportController(ReportService reports){this.reports=reports;}
    @GetMapping("/reports/weekly")
    public WeeklyReport weekly(@RequestParam(required=false)LocalDate date,@AuthenticationPrincipal Jwt jwt){
        return reports.weekly(AuthenticatedUser.id(jwt),date);
    }
    @GetMapping("/reports/monthly")
    public MonthlyReport monthly(@RequestParam(required=false)LocalDate date,@AuthenticationPrincipal Jwt jwt){
        return reports.monthly(AuthenticatedUser.id(jwt),date);
    }
    @GetMapping("/exercises/{exerciseId}/classification")
    public PerformanceClassification classification(@PathVariable UUID exerciseId,@AuthenticationPrincipal Jwt jwt){
        return reports.classification(AuthenticatedUser.id(jwt),exerciseId);
    }
}
