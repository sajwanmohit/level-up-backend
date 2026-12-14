package com.levelup.service;
import com.levelup.dto.NutritionDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @Transactional
public class NutritionService {
    private final NutritionLogRepository logs;
    private final UserRepository users;
    public NutritionService(NutritionLogRepository logs,UserRepository users){this.logs=logs;this.users=users;}
    public EntryResponse upsert(UUID userId,EntryRequest request){
        User user=users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User",userId));
        NutritionLog log=logs.findByUserIdAndLogDate(userId,request.date()).orElse(null);
        if(log==null) log=logs.save(new NutritionLog(user,request.date(),request.calories(),request.protein(),
                request.carbohydrates(),request.fats(),request.fibre()));
        else log.update(request.calories(),request.protein(),request.carbohydrates(),request.fats(),request.fibre());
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
}
