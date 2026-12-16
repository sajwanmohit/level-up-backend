package com.levelup.service;

import com.levelup.dto.ProgrammeDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProgrammeService {
    private final FitnessProfileRepository profiles;
    private final PreferredTrainingDayRepository preferredDays;
    private final EquipmentPreferenceRepository equipmentPreferences;
    private final MovementRestrictionRepository restrictions;
    private final ExerciseRepository exercises;
    private final TrainingProgrammeRepository programmes;
    private final ProgrammeWeekRepository weeks;
    private final ProgrammeDayRepository days;
    private final ProgrammeExerciseRepository programmeExercises;
    private final UserRepository users;

    public ProgrammeService(FitnessProfileRepository profiles,PreferredTrainingDayRepository preferredDays,
                            EquipmentPreferenceRepository equipmentPreferences,MovementRestrictionRepository restrictions,
                            ExerciseRepository exercises,TrainingProgrammeRepository programmes,
                            ProgrammeWeekRepository weeks,ProgrammeDayRepository days,
                            ProgrammeExerciseRepository programmeExercises,UserRepository users){
        this.profiles=profiles;this.preferredDays=preferredDays;this.equipmentPreferences=equipmentPreferences;
        this.restrictions=restrictions;this.exercises=exercises;this.programmes=programmes;this.weeks=weeks;
        this.days=days;this.programmeExercises=programmeExercises;this.users=users;
    }

    public ProgrammeResponse generate(UUID userId,GenerateRequest request){
        FitnessProfile profile=profiles.findByUserId(userId).orElseThrow(() ->
                new ResourceNotFoundException("Fitness profile",userId));
        if(request.durationWeeks()<8||request.durationWeeks()>12)
            throw new IllegalArgumentException("Programme duration must be between 8 and 12 weeks");
        List<java.time.DayOfWeek> selected=preferredDays.findByProfileId(profile.getId()).stream()
                .map(PreferredTrainingDay::getDayOfWeek).sorted().toList();
        if(selected.size()!=profile.getTrainingFrequency())
            throw new IllegalArgumentException("Profile preferred training days do not match training frequency");

        TrainingProgramme active=programmes.findFirstByUserIdAndStatusOrderByVersionDesc(userId,ProgrammeStatus.ACTIVE).orElse(null);
        int next=programmes.findTopByUserIdOrderByVersionDesc(userId).map(p->p.getVersion()+1).orElse(1);
        LocalDate start=request.startDate()==null?LocalDate.now():request.startDate();
        String name=request.name()==null||request.name().isBlank()?deterministicName(profile):request.name().trim();
        User user=users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User",userId));
        String inputs="{\"primaryGoal\":\""+profile.getPrimaryGoal()+"\",\"experience\":\""+profile.getExperienceLevel()
                +"\",\"frequency\":"+profile.getTrainingFrequency()+",\"durationMinutes\":"+profile.getWorkoutDurationMinutes()
                +"\",\"durationWeeks\":"+request.durationWeeks()+",\"days\":\""+selected+"\"}";
        TrainingProgramme programme=new TrainingProgramme(user,name,ProgrammeStatus.DRAFT,next,start,
                start.plusWeeks(request.durationWeeks()),request.durationWeeks(),inputs,
                request.changeRationale(),active);
        programme=programmes.save(programme);

        List<EquipmentPreference> available=equipmentPreferences.findByProfileId(profile.getId());
        Set<String> equipment=available.stream().map(EquipmentPreference::getEquipment)
                .map(v->v.toLowerCase(Locale.ROOT))
                .collect(java.util.stream.Collectors.toSet());
        Set<UUID> restricted=restrictions.findByProfileId(profile.getId()).stream()
                .map(MovementRestriction::getExercise).filter(Objects::nonNull).map(Exercise::getId)
                .collect(java.util.stream.Collectors.toSet());
        List<Exercise> catalog=exercises.findAllByOrderByNameAsc().stream()
                .filter(e->equipment.isEmpty()||e.getEquipment()==null||
                        equipment.contains(e.getEquipment().toLowerCase(Locale.ROOT)))
                .filter(e->!restricted.contains(e.getId())).toList();
        if(catalog.isEmpty()) throw new IllegalArgumentException("No equipment-compatible, unrestricted exercises are available");

        for(int week=1;week<=request.durationWeeks();week++){
            ProgrammeWeek programmeWeek=weeks.save(new ProgrammeWeek(programme,week,week<5?"Foundation":week<9?"Development":"Deload"));
            for(java.time.DayOfWeek day:selected){
                String split=splitName(selected.indexOf(day),selected.size());
                ProgrammeDay programmeDay=days.save(new ProgrammeDay(programmeWeek,day,split,null));
                List<Exercise> choices=selectExercises(catalog,split,week,profile);
                int sets=setsFor(profile,week);
                int[] reps=repsFor(profile);
                for(int i=0;i<choices.size();i++){
                    Exercise exercise=choices.get(i);
                    BigDecimal rpe=new BigDecimal(profile.getExperienceLevel()==ExperienceLevel.BEGINNER?"7.0":"8.0");
                    BigDecimal rir=new BigDecimal(profile.getExperienceLevel()==ExperienceLevel.BEGINNER?"3.0":"2.0");
                    String progression=week%4==0?"Deload 10%; compare performance":"Add 1-2 repetitions; then add load";
                    programmeExercises.save(new ProgrammeExercise(programmeDay,exercise,i+1,sets,reps[0],reps[1],
                            restSeconds(exercise),rpe,rir,progression));
                }
            }
        }
        return detail(programme);
    }

    public ProgrammeResponse activate(UUID userId,UUID programmeId){
        TrainingProgramme programme=programmes.findById(programmeId).orElseThrow(() -> new ResourceNotFoundException("Programme",programmeId));
        if(!programme.getUser().getId().equals(userId)) throw new org.springframework.security.access.AccessDeniedException("User does not own this programme");
        programmes.findFirstByUserIdAndStatusOrderByVersionDesc(userId,ProgrammeStatus.ACTIVE).ifPresent(active->active.replace());
        programme.activate(LocalDate.now());
        return detail(programme);
    }

    @Transactional(readOnly=true)
    public ProgrammeResponse active(UUID userId){
        return programmes.findFirstByUserIdAndStatusOrderByVersionDesc(userId,ProgrammeStatus.ACTIVE)
                .map(this::detail).orElseThrow(() -> new ResourceNotFoundException("Active programme",userId));
    }
    public ProgrammeResponse complete(UUID userId,UUID programmeId){
        TrainingProgramme programme=programmes.findById(programmeId)
                .orElseThrow(() -> new ResourceNotFoundException("Programme",programmeId));
        if(!programme.getUser().getId().equals(userId))
            throw new org.springframework.security.access.AccessDeniedException("User does not own this programme");
        programme.complete();
        return detail(programme);
    }
    @Transactional(readOnly=true)
    public List<ProgrammeResponse> history(UUID userId){
        return programmes.findByUserIdOrderByVersionDesc(userId).stream().map(this::detail).toList();
    }

    private ProgrammeResponse detail(TrainingProgramme programme){
        List<ProgrammeWeekResponse> weekResponses=new ArrayList<>();
        for(ProgrammeWeek w:weeks.findByProgrammeIdOrderByWeekNumberAsc(programme.getId())){
            List<ProgrammeDayResponse> dayResponses=new ArrayList<>();
            for(ProgrammeDay d:days.findByWeekIdOrderByDayOfWeekAsc(w.getId())){
                List<ExercisePrescription> prescriptions=new ArrayList<>();
                for(ProgrammeExercise p:programmeExercises.findByProgrammeDayIdOrderByExerciseOrderAsc(d.getId())){
                    prescriptions.add(new ExercisePrescription(p.getId(),p.getExercise().getId(),p.getExercise().getName(),
                            p.getExerciseOrder(),p.getTargetSets(),p.getTargetRepsMin(),p.getTargetRepsMax(),
                            p.getRestSeconds(),p.getTargetRpe(),p.getTargetRir(),p.getProgressionTarget()));
                }
                dayResponses.add(new ProgrammeDayResponse(d.getId(),d.getDayOfWeek().name(),d.getName(),d.getNotes(),prescriptions));
            }
            weekResponses.add(new ProgrammeWeekResponse(w.getId(),w.getWeekNumber(),w.getPhase(),dayResponses));
        }
        return new ProgrammeResponse(programme.getId(),programme.getName(),programme.getStatus(),programme.getVersion(),
                programme.getStartDate(),programme.getEndDate(),programme.getDurationWeeks(),programme.getGenerationInputs(),
                programme.getChangeRationale(),weekResponses);
    }

    private List<Exercise> selectExercises(List<Exercise> catalog,String split,int week,FitnessProfile profile){
        List<Exercise> selected=new ArrayList<>();
        for(Exercise e:catalog){
            String muscle=(e.getMuscleGroup()==null?"":e.getMuscleGroup()).toUpperCase(Locale.ROOT);
            boolean match=split.contains("FULL") || (split.contains("UPPER") && !muscle.contains("LEG")) ||
                    (split.contains("LOWER") && (muscle.contains("LEG")||muscle.contains("GLUTE")||muscle.contains("CALF"))) ||
                    (split.contains("PUSH") && (muscle.contains("CHEST")||muscle.contains("SHOULDER")||muscle.contains("TRICEP"))) ||
                    (split.contains("PULL") && (muscle.contains("BACK")||muscle.contains("BICEP")||muscle.contains("TRAP")));
            if(match) selected.add(e);
        }
        if(selected.isEmpty()) selected.addAll(catalog);
        int target=profile.getWorkoutDurationMinutes()<45?2:profile.getWorkoutDurationMinutes()<75?3:4;
        if(selected.size()>target) Collections.shuffle(selected,new Random(stableSeed(split,week)));
        return selected.stream().limit(target).toList();
    }
    private int stableSeed(String split,int week){return 31*split.hashCode()+week;}
    private String splitName(int index,int frequency){
        if(frequency==2) return index%2==0?"UPPER":"LOWER";
        if(frequency==3) return index==0?"PUSH":index==1?"PULL":"LOWER";
        if(frequency==4) return index==0||index==2?"UPPER":"LOWER";
        if(frequency==5) return new String[]{"PUSH","PULL","LOWER","UPPER","FULL"}[index];
        return new String[]{"PUSH","PULL","LOWER","UPPER","FULL","LOWER"}[index];
    }
    private String deterministicName(FitnessProfile profile){return profile.getPrimaryGoal().name().toLowerCase(Locale.ROOT)+" "+profile.getTrainingFrequency()+"-day programme";}
    private int setsFor(FitnessProfile profile,int week){int base=profile.getExperienceLevel()==ExperienceLevel.BEGINNER?3:4; return week%4==0?Math.max(2,base-1):base;}
    private int[] repsFor(FitnessProfile profile){
        if(profile.getPrimaryGoal()==FitnessGoalType.STRENGTH)return new int[]{3,5};
        if(profile.getPrimaryGoal()==FitnessGoalType.ENDURANCE)return new int[]{12,15};
        return new int[]{8,12};
    }
    private int restSeconds(Exercise exercise){
        String movement=exercise.getMovementPattern()==null?"":exercise.getMovementPattern().toLowerCase(Locale.ROOT);
        return movement.contains("squat")||movement.contains("hinge")||exercise.isCompound()?150:90;
    }
}
