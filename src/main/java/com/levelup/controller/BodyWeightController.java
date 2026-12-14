package com.levelup.controller;
import com.levelup.dto.BodyWeightDtos.*;
import com.levelup.config.AuthenticatedUser;
import com.levelup.service.BodyWeightService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/body-weight")
public class BodyWeightController {
    private final BodyWeightService service;
    public BodyWeightController(BodyWeightService service){this.service=service;}
    @PutMapping
    public ResponseEntity<EntryResponse> upsert(@Valid @RequestBody EntryRequest request,@AuthenticationPrincipal Jwt jwt){
        return ResponseEntity.ok(service.upsert(AuthenticatedUser.id(jwt),request));
    }
    @GetMapping
    public List<EntryResponse> history(@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,@AuthenticationPrincipal Jwt jwt){
        return service.history(AuthenticatedUser.id(jwt),from,to);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,@AuthenticationPrincipal Jwt jwt){
        service.delete(AuthenticatedUser.id(jwt),id);return ResponseEntity.noContent().build();
    }
}
