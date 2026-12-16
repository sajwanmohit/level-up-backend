package com.levelup.controller;
import com.levelup.dto.ScheduleDtos.*;
import com.levelup.config.AuthenticatedUser;
import com.levelup.service.ScheduleService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/schedules")
public class ScheduleController {
    private final ScheduleService schedules;
    public ScheduleController(ScheduleService schedules){this.schedules=schedules;}
    @GetMapping
    public List<ScheduleResponse> week(@RequestParam(required=false) LocalDate date,@AuthenticationPrincipal Jwt jwt){
        return schedules.week(AuthenticatedUser.id(jwt),date);
    }
    @PostMapping("/{id}/start")
    public ScheduleResponse start(@PathVariable UUID id,@AuthenticationPrincipal Jwt jwt){return schedules.start(AuthenticatedUser.id(jwt),id);}
    @PostMapping("/{id}/reschedule")
    public ScheduleResponse reschedule(@PathVariable UUID id,@Valid @RequestBody RescheduleRequest request,@AuthenticationPrincipal Jwt jwt){return schedules.reschedule(AuthenticatedUser.id(jwt),id,request);}
    @PostMapping("/{id}/complete")
    public ScheduleResponse complete(@PathVariable UUID id,@Valid @RequestBody CompleteScheduleRequest request,@AuthenticationPrincipal Jwt jwt){return schedules.complete(AuthenticatedUser.id(jwt),id,request);}
    @PostMapping("/{id}/miss")
    public ScheduleResponse miss(@PathVariable UUID id,@AuthenticationPrincipal Jwt jwt){return schedules.miss(AuthenticatedUser.id(jwt),id);}
    @GetMapping("/adherence")
    public AdherenceResponse adherence(@RequestParam(required=false) LocalDate date,@AuthenticationPrincipal Jwt jwt){return schedules.adherence(AuthenticatedUser.id(jwt),date);}
}
