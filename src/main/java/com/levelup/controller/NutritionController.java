package com.levelup.controller;
import com.levelup.dto.NutritionDtos.*;
import com.levelup.config.AuthenticatedUser;
import com.levelup.service.NutritionService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import java.net.URI;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/nutrition")
public class NutritionController {
    private final NutritionService service;
    public NutritionController(NutritionService service){this.service=service;}
    @GetMapping("/daily")
    public DailyResponse daily(@RequestParam LocalDate date,@AuthenticationPrincipal Jwt jwt){
        return service.daily(AuthenticatedUser.id(jwt),date);
    }
    @PostMapping("/daily/{date}/meals")
    public ResponseEntity<MealResponse> addMeal(@PathVariable LocalDate date,@Valid @RequestBody MealRequest request,
                                                 @AuthenticationPrincipal Jwt jwt){
        MealResponse response=service.addMeal(AuthenticatedUser.id(jwt),date,request);
        return ResponseEntity.created(URI.create("/api/v1/nutrition/meals/"+response.id())).body(response);
    }
    @DeleteMapping("/meals/{id}")
    public ResponseEntity<Void> deleteMeal(@PathVariable UUID id,@AuthenticationPrincipal Jwt jwt){
        service.deleteMeal(AuthenticatedUser.id(jwt),id);
        return ResponseEntity.noContent().build();
    }
    @PostMapping("/daily")
    public ResponseEntity<EntryResponse> createDaily(@Valid @RequestBody EntryRequest request,@AuthenticationPrincipal Jwt jwt){
        EntryResponse response=service.create(AuthenticatedUser.id(jwt),request);
        return ResponseEntity.created(URI.create("/api/v1/nutrition/daily?date="+response.date())).body(response);
    }
    @PutMapping("/daily/{date}")
    public EntryResponse updateDaily(@PathVariable LocalDate date,@Valid @RequestBody EntryRequest request,@AuthenticationPrincipal Jwt jwt){
        return service.update(AuthenticatedUser.id(jwt),date,request);
    }
    @PutMapping
    public ResponseEntity<EntryResponse> upsert(@Valid @RequestBody EntryRequest request,@AuthenticationPrincipal Jwt jwt){return ResponseEntity.ok(service.upsert(AuthenticatedUser.id(jwt),request));}
    @PostMapping("/copy-previous")
    public EntryResponse copyPrevious(@RequestParam(required=false)LocalDate date,@AuthenticationPrincipal Jwt jwt){return service.copyPreviousDay(AuthenticatedUser.id(jwt),date);}
    @GetMapping
    public List<EntryResponse> history(@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,@AuthenticationPrincipal Jwt jwt){return service.history(AuthenticatedUser.id(jwt),from,to);}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,@AuthenticationPrincipal Jwt jwt){service.delete(AuthenticatedUser.id(jwt),id);return ResponseEntity.noContent().build();}
}
