package com.levelup.service;

import com.levelup.dto.ApiDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.util.List;
import java.util.UUID;
import com.levelup.dto.ExerciseCatalogDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

@Service
@Transactional
public class CatalogService {
    private final UserRepository users;
    private final ExerciseRepository exercises;
    public CatalogService(UserRepository users, ExerciseRepository exercises) { this.users = users; this.exercises = exercises; }
    @PreAuthorize("hasAuthority('LEVELUP_CATALOG_MANAGER')")
    public ExerciseResponse createExercise(ExerciseRequest request) {
        Exercise exercise=new Exercise(request.name(),request.description(),request.muscleGroup(),request.equipment(),
                request.movementType(),request.compound());
        exercise.update(request.name(),request.description(),request.muscleGroup(),request.equipment(),
                request.movementType(),request.compound(),request.secondaryMuscleGroups(),request.movementPattern(),
                request.difficulty(),request.executionInstructions(),request.mediaProvider(),request.mediaReference());
        return ExerciseResponse.from(exercises.save(exercise));
    }
    @Transactional(readOnly = true)
    public List<ExerciseResponse> exercises() { return exercises.findAllByOrderByNameAsc().stream().map(ExerciseResponse::from).toList(); }
    public User user(UUID id) { return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id)); }
    public Exercise exercise(UUID id) { return exercises.findById(id).orElseThrow(() -> new ResourceNotFoundException("Exercise", id)); }
    @PreAuthorize("hasAuthority('LEVELUP_CATALOG_MANAGER')")
    public ExerciseDetailResponse updateExercise(UUID id, ExerciseUpdateRequest r) {
        Exercise exercise=exercise(id);
        exercise.update(r.name(),r.description(),r.muscleGroup(),r.equipment(),r.movementType(),r.compound(),
                r.secondaryMuscleGroups(),r.movementPattern(),r.difficulty(),r.executionInstructions(),
                r.mediaProvider(),r.mediaReference());
        return detail(exercises.save(exercise));
    }
    @PreAuthorize("hasAuthority('LEVELUP_CATALOG_MANAGER')")
    public void deleteExercise(UUID id) {
        exercises.delete(exercise(id));
    }
    public java.util.List<ExerciseDetailResponse> filter(String equipment,String muscleGroup,String avoid) {
        return exercises.findAllByOrderByNameAsc().stream()
                .filter(e -> equipment==null || (e.getEquipment()!=null && e.getEquipment().toLowerCase(java.util.Locale.ROOT).contains(equipment.toLowerCase(java.util.Locale.ROOT))))
                .filter(e -> muscleGroup==null || ((e.getMuscleGroup()!=null && e.getMuscleGroup().toLowerCase(java.util.Locale.ROOT).contains(muscleGroup.toLowerCase(java.util.Locale.ROOT))) ||
                        (e.getSecondaryMuscleGroups()!=null && e.getSecondaryMuscleGroups().toLowerCase(java.util.Locale.ROOT).contains(muscleGroup.toLowerCase(java.util.Locale.ROOT)))))
                .filter(e -> avoid==null || e.getName()==null || !e.getName().toLowerCase(java.util.Locale.ROOT).contains(avoid.toLowerCase(java.util.Locale.ROOT)))
                .map(this::detail).toList();
    }
    private ExerciseDetailResponse detail(Exercise e) {
        return new ExerciseDetailResponse(e.getId(),e.getName(),e.getDescription(),e.getMuscleGroup(),
                e.getSecondaryMuscleGroups(),e.getEquipment(),e.getMovementType(),e.getMovementPattern(),
                e.getDifficulty(),e.isCompound(),e.getExecutionInstructions(),e.getMediaProvider(),e.getMediaReference());
    }
}
