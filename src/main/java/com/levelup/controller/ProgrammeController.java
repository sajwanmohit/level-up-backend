package com.levelup.controller;
import com.levelup.dto.ProgrammeDtos.*;
import com.levelup.config.AuthenticatedUser;
import com.levelup.service.ProgrammeService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/programmes")
public class ProgrammeController {
    private final ProgrammeService programmes;
    public ProgrammeController(ProgrammeService programmes){this.programmes=programmes;}
    @PostMapping("/generate")
    public ResponseEntity<ProgrammeResponse> generate(@Valid @RequestBody GenerateRequest request,@AuthenticationPrincipal Jwt jwt){
        return ResponseEntity.ok(programmes.generate(AuthenticatedUser.id(jwt),request));
    }
    @PostMapping("/{id}/activate")
    public ProgrammeResponse activate(@PathVariable UUID id,@AuthenticationPrincipal Jwt jwt){
        return programmes.activate(AuthenticatedUser.id(jwt),id);
    }
    @GetMapping("/active")
    public ProgrammeResponse active(@AuthenticationPrincipal Jwt jwt){return programmes.active(AuthenticatedUser.id(jwt));}
    @GetMapping("/history")
    public List<ProgrammeResponse> history(@AuthenticationPrincipal Jwt jwt){return programmes.history(AuthenticatedUser.id(jwt));}
    @PostMapping("/{id}/complete")
    public ProgrammeResponse complete(@PathVariable java.util.UUID id,@AuthenticationPrincipal Jwt jwt){
        return programmes.complete(AuthenticatedUser.id(jwt),id);
    }
}
