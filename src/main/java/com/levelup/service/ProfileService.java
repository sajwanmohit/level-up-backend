package com.levelup.service;

import com.levelup.dto.ProfileDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProfileService {
    private final UserRepository users;
    private final FitnessProfileRepository profiles;
    private final FitnessGoalRepository goals;
    private final PreferredTrainingDayRepository days;
    private final EquipmentPreferenceRepository equipment;
    private final MusclePriorityRepository priorities;
    private final MovementRestrictionRepository restrictions;
    private final ExerciseRepository exercises;

    public ProfileService(UserRepository users, FitnessProfileRepository profiles, FitnessGoalRepository goals,
                          PreferredTrainingDayRepository days, EquipmentPreferenceRepository equipment,
                          MusclePriorityRepository priorities, MovementRestrictionRepository restrictions,
                          ExerciseRepository exercises) {
        this.users=users; this.profiles=profiles; this.goals=goals; this.days=days;
        this.equipment=equipment; this.priorities=priorities; this.restrictions=restrictions; this.exercises=exercises;
    }

    @Transactional(readOnly=true)
    public ProfileResponse get(UUID userId) {
        FitnessProfile profile=profiles.findByUserId(userId).orElseThrow(() ->
                new ResourceNotFoundException("Fitness profile", userId));
        return response(profile);
    }

    public ProfileResponse update(UUID userId, ProfileRequest r) {
        if (r.preferredTrainingDays().size()!=r.preferredTrainingDays().stream().distinct().count())
            throw new IllegalArgumentException("Preferred training days must be unique");
        if (r.preferredTrainingDays().size()!=r.trainingFrequency())
            throw new IllegalArgumentException("Training frequency must match the number of preferred training days");
        try {
            ZoneId.of(r.timezone());
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Timezone must be a valid IANA timezone",ex);
        }

        User user=users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        FitnessProfile profile=profiles.findByUserId(userId).orElseGet(() -> profiles.save(new FitnessProfile(user)));
        profile.update(r.primaryGoal(),r.experienceLevel(),r.ageYears(),r.heightCm(),
                r.yearsTraining()==null?java.math.BigDecimal.ZERO:r.yearsTraining(),
                r.monthsTraining(),r.trainingFrequency(),r.currentTrainingFrequency(),r.workoutDurationMinutes(),
                r.gymEnvironment(),r.timezone(),r.squatFamiliarity(),r.benchPressFamiliarity(),
                r.deadliftFamiliarity(),r.overheadPressFamiliarity(),r.currentProgrammeStatus(),r.injuryOrMovementNotes());

        goals.deleteByProfileId(profile.getId());
        goals.save(new FitnessGoal(profile,r.primaryGoal(),1,true));
        for (GoalRequest goal:r.secondaryGoals()) {
            if (goal.goal()==r.primaryGoal()) throw new IllegalArgumentException("Primary and secondary goals must be distinct");
            goals.save(new FitnessGoal(profile,goal.goal(),goal.priority(),goal.primary()));
        }
        days.deleteByProfileId(profile.getId());
        r.preferredTrainingDays().forEach(day -> days.save(new PreferredTrainingDay(profile,day)));
        equipment.deleteByProfileId(profile.getId());
        r.equipment().stream().filter(v->v!=null&&!v.isBlank()).distinct()
                .forEach(value -> equipment.save(new EquipmentPreference(profile,value.trim())));
        priorities.deleteByProfileId(profile.getId());
        r.musclePriorities().forEach(p -> priorities.save(new MusclePriority(profile,p.muscleGroup().trim(),p.priority())));
        restrictions.deleteByProfileId(profile.getId());
        for (RestrictionRequest restriction:r.restrictions()) {
            Exercise exercise=restriction.exerciseId()==null?null:exercises.findById(restriction.exerciseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Exercise",restriction.exerciseId()));
            restrictions.save(new MovementRestriction(profile,exercise,restriction.restrictionText()));
        }
        return response(profile);
    }

    public void initializeForSignup(User user) {
        FitnessProfile profile=profiles.save(new FitnessProfile(user));
        goals.save(new FitnessGoal(profile,FitnessGoalType.GENERAL_FITNESS,1,true));
        days.save(new PreferredTrainingDay(profile,java.time.DayOfWeek.MONDAY));
        days.save(new PreferredTrainingDay(profile,java.time.DayOfWeek.WEDNESDAY));
        days.save(new PreferredTrainingDay(profile,java.time.DayOfWeek.FRIDAY));
    }

    private ProfileResponse response(FitnessProfile profile) {
        UUID profileId=profile.getId();
        List<GoalRequest> secondaryGoals=goals.findByProfileIdOrderByPriorityAsc(profileId).stream()
                .filter(g->!g.isPrimary()).map(g->new GoalRequest(g.getGoal(),g.getPriority(),g.isPrimary())).toList();
        List<MusclePriorityRequest> musclePriorities=priorities.findByProfileIdOrderByPriorityAsc(profileId).stream()
                .map(p->new MusclePriorityRequest(p.getMuscleGroup(),p.getPriority())).toList();
        List<RestrictionResponse> restrictionResponses=restrictions.findByProfileId(profileId).stream()
                .map(r->new RestrictionResponse(r.getId(),r.getExercise()==null?null:r.getExercise().getId(),
                        r.getExercise()==null?null:r.getExercise().getName(),r.getRestrictionText())).toList();
        return new ProfileResponse(profile.getId(),profile.getUser().getId(),profile.getPrimaryGoal(),profile.getExperienceLevel(),
                profile.getAgeYears(),profile.getHeightCm(),
                profile.getYearsTraining(),profile.getMonthsTraining(),profile.getTrainingFrequency(),
                profile.getCurrentTrainingFrequency(),profile.getWorkoutDurationMinutes(),profile.getGymEnvironment(),
                profile.getTimezone(),profile.getSquatFamiliarity(),profile.getBenchPressFamiliarity(),
                profile.getDeadliftFamiliarity(),profile.getOverheadPressFamiliarity(),
                profile.getCurrentProgrammeStatus(),profile.getInjuryOrMovementNotes(),
                days.findByProfileId(profileId).stream().map(PreferredTrainingDay::getDayOfWeek).toList(),
                equipment.findByProfileId(profileId).stream().map(EquipmentPreference::getEquipment).toList(),
                secondaryGoals,musclePriorities,restrictionResponses);
    }
}
