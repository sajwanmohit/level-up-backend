package com.levelup.controller;

import com.levelup.dto.ApiDtos.*;
import com.levelup.service.CatalogService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import com.levelup.dto.ExerciseCatalogDtos.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogService catalog;
    public CatalogController(CatalogService catalog) { this.catalog = catalog; }
    @GetMapping("/exercises")
    public List<ExerciseResponse> exercises() { return catalog.exercises(); }
    @PostMapping("/exercises")
    public ResponseEntity<ExerciseResponse> createExercise(@Valid @RequestBody ExerciseRequest request) {
        ExerciseResponse response = catalog.createExercise(request);
        return ResponseEntity.created(URI.create("/api/v1/exercises/" + response.id())).body(response);
    }
    @PutMapping("/exercises/{id}")
    public ExerciseDetailResponse updateExercise(@PathVariable java.util.UUID id, @Valid @RequestBody ExerciseUpdateRequest request) {
        return catalog.updateExercise(id, request);
    }
    @DeleteMapping("/exercises/{id}")
    public ResponseEntity<Void> deleteExercise(@PathVariable java.util.UUID id) {
        catalog.deleteExercise(id);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/exercises/filter")
    public List<ExerciseDetailResponse> filterExercises(@RequestParam(required=false) String equipment,
                                                         @RequestParam(required=false) String muscleGroup,
                                                         @RequestParam(required=false) String avoid) {
        return catalog.filter(equipment,muscleGroup,avoid);
    }
}
