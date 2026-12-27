package com.levelup.service;
import com.levelup.dto.NutritionDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ConflictException;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @Transactional
public class NutritionService {
    private final NutritionLogRepository logs;
    private final NutritionMealRepository meals;
    private final UserRepository users;
    public NutritionService(NutritionLogRepository logs,NutritionMealRepository meals,UserRepository users){
        this.logs=logs;this.meals=meals;this.users=users;
    }

    @Transactional(readOnly=true)
    public DailyResponse daily(UUID userId,LocalDate date){
        List<NutritionMeal> dayMeals=meals.findByUserIdAndMealDateOrderByCreatedAtAsc(userId,date);
        NutritionTotals consumed;
        if(dayMeals.isEmpty()) {
            NutritionLog dailyLog=logs.findByUserIdAndLogDate(userId,date).orElse(null);
            consumed=dailyLog==null?zeroTotals():new NutritionTotals(dailyLog.getCalories(),dailyLog.getProtein(),
                    dailyLog.getCarbohydrates(),dailyLog.getFats(),dailyLog.getFibre());
        } else {
            consumed=totalFoods(dayMeals);
        }
        return new DailyResponse(date,consumed,new NutritionTotals(null,null,null,null,null),
                dayMeals.stream().map(this::mealResponse).toList());
    }

    public MealResponse addMeal(UUID userId,LocalDate date,MealRequest request){
        User user=users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User",userId));
        NutritionMeal meal=new NutritionMeal(user,date,request.name());
        for(int i=0;i<request.foods().size();i++) {
            FoodRequest food=request.foods().get(i);
            meal.addFood(new NutritionFoodEntry(meal,i,food.name(),food.servingSize(),food.calories(),
                    food.protein(),food.carbohydrates(),food.fat(),food.fibre()));
        }
        return mealResponse(meals.save(meal));
    }

    public void deleteMeal(UUID userId,UUID mealId){
        NutritionMeal meal=meals.findById(mealId)
                .orElseThrow(() -> new ResourceNotFoundException("Nutrition meal",mealId));
        if(!meal.getUser().getId().equals(userId))
            throw new org.springframework.security.access.AccessDeniedException("User does not own this meal");
        meals.delete(meal);
    }

    public EntryResponse create(UUID userId,EntryRequest request){
        if(logs.existsByUserIdAndLogDate(userId,request.date()))
            throw new ConflictException("Nutrition entry already exists for " + request.date());
        User user=users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User",userId));
        return response(logs.save(new NutritionLog(user,request.date(),request.calories(),request.protein(),
                request.carbohydrates(),request.fats(),request.fibre())));
    }

    public EntryResponse update(UUID userId,LocalDate date,EntryRequest request){
        if(!date.equals(request.date()))
            throw new IllegalArgumentException("The request date must match the nutrition entry date");
        NutritionLog log=logs.findByUserIdAndLogDate(userId,date)
                .orElseThrow(() -> new ResourceNotFoundException("Nutrition entry",date));
        log.update(request.calories(),request.protein(),request.carbohydrates(),request.fats(),request.fibre());
        return response(log);
    }

    public EntryResponse upsert(UUID userId,EntryRequest request){
        NutritionLog log=logs.findByUserIdAndLogDate(userId,request.date()).orElse(null);
        if(log==null) {
            User user=users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User",userId));
            log=logs.save(new NutritionLog(user,request.date(),request.calories(),request.protein(),
                    request.carbohydrates(),request.fats(),request.fibre()));
        } else {
            log.update(request.calories(),request.protein(),request.carbohydrates(),request.fats(),request.fibre());
        }
        return response(log);
    }
    public EntryResponse copyPreviousDay(UUID userId,LocalDate date){
        LocalDate targetDate=date==null?LocalDate.now():date;
        NutritionLog previous=logs.findByUserIdAndLogDate(userId,targetDate.minusDays(1))
                .orElseThrow(() -> new ResourceNotFoundException("Previous nutrition entry",targetDate.minusDays(1)));
        EntryRequest request=new EntryRequest(targetDate,previous.getCalories(),previous.getProtein(),
                previous.getCarbohydrates(),previous.getFats(),previous.getFibre());
        return upsert(userId,request);
    }
    @Transactional(readOnly=true)
    public List<EntryResponse> history(UUID userId,LocalDate from,LocalDate to){
        if(from==null)from=LocalDate.now().minusMonths(1);
        if(to==null)to=LocalDate.now();
        if(to.isBefore(from))throw new IllegalArgumentException("Invalid nutrition date range");
        return logs.findByUserIdAndLogDateBetweenOrderByLogDateAsc(userId,from,to).stream().map(this::response).toList();
    }
    public void delete(UUID userId,UUID id){
        NutritionLog log=logs.findById(id).orElseThrow(() -> new ResourceNotFoundException("Nutrition entry",id));
        if(!log.getUser().getId().equals(userId))throw new org.springframework.security.access.AccessDeniedException("User does not own this entry");
        logs.delete(log);
    }
    private EntryResponse response(NutritionLog l){return new EntryResponse(l.getId(),l.getLogDate(),l.getCalories(),
            l.getProtein(),l.getCarbohydrates(),l.getFats(),l.getFibre());}
    private NutritionTotals zeroTotals(){
        BigDecimal zero=BigDecimal.ZERO;
        return new NutritionTotals(zero,zero,zero,zero,zero);
    }
    private NutritionTotals totalFoods(List<NutritionMeal> dayMeals){
        BigDecimal calories=BigDecimal.ZERO,protein=BigDecimal.ZERO,carbohydrates=BigDecimal.ZERO;
        BigDecimal fat=BigDecimal.ZERO,fibre=BigDecimal.ZERO;
        for(NutritionMeal meal:dayMeals) for(NutritionFoodEntry food:meal.getFoods()) {
            calories=calories.add(food.getCalories());
            protein=protein.add(food.getProtein());
            carbohydrates=carbohydrates.add(food.getCarbohydrates());
            fat=fat.add(food.getFat());
            fibre=fibre.add(food.getFibre());
        }
        return new NutritionTotals(calories,protein,carbohydrates,fat,fibre);
    }
    private MealResponse mealResponse(NutritionMeal meal){
        List<FoodResponse> foods=meal.getFoods().stream().map(food->new FoodResponse(food.getId(),food.getName(),
                food.getServingSize(),food.getCalories(),food.getProtein(),food.getCarbohydrates(),
                food.getFat(),food.getFibre())).toList();
        return new MealResponse(meal.getId(),meal.getName(),foods);
    }
}
