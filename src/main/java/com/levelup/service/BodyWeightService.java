package com.levelup.service;
import com.levelup.dto.BodyWeightDtos.*;
import com.levelup.entity.*;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.*;
import java.time.LocalDate;
import java.util.*;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @Transactional
public class BodyWeightService {
    private final BodyWeightEntryRepository entries;
    private final UserRepository users;
    public BodyWeightService(BodyWeightEntryRepository entries,UserRepository users){this.entries=entries;this.users=users;}
    public EntryResponse upsert(UUID userId,EntryRequest request){
        User user=users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User",userId));
        BodyWeightEntry entry=entries.findByUserIdAndEntryDate(userId,request.date()).orElse(null);
        if(entry==null) entry=entries.save(new BodyWeightEntry(user,request.date(),request.weight(),request.unit().toUpperCase(Locale.ROOT)));
        else entry.update(request.date(),request.weight(),request.unit().toUpperCase(Locale.ROOT));
        return response(entry);
    }
    @Transactional(readOnly=true)
    public List<EntryResponse> history(UUID userId,LocalDate from,LocalDate to){
        if(from==null) from=LocalDate.now().minusMonths(1);
        if(to==null) to=LocalDate.now();
        if(to.isBefore(from)) throw new IllegalArgumentException("Invalid body-weight date range");
        return entries.findByUserIdAndEntryDateBetweenOrderByEntryDateAsc(userId,from,to).stream().map(this::response).toList();
    }
    public void delete(UUID userId,UUID id){
        BodyWeightEntry entry=entries.findById(id).orElseThrow(() -> new ResourceNotFoundException("Body-weight entry",id));
        if(!entry.getUser().getId().equals(userId)) throw new org.springframework.security.access.AccessDeniedException("User does not own this entry");
        entries.delete(entry);
    }
    private EntryResponse response(BodyWeightEntry e){return new EntryResponse(e.getId(),e.getEntryDate(),e.getWeight(),e.getUnit());}
}
