package com.levelup.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.levelup.dto.NutritionDtos.EntryRequest;
import com.levelup.entity.NutritionLog;
import com.levelup.entity.User;
import com.levelup.exception.ConflictException;
import com.levelup.exception.ResourceNotFoundException;
import com.levelup.repository.NutritionLogRepository;
import com.levelup.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NutritionServiceTest {
    private final NutritionLogRepository logs = mock(NutritionLogRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final NutritionService service = new NutritionService(logs, users);
    private final UUID userId = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2026, 12, 16);

    @Test
    void createsOneDailyRecordAndRejectsDuplicateDates() {
        User user = new User("Athlete", "athlete@example.com");
        when(logs.existsByUserIdAndLogDate(userId, date)).thenReturn(false, true);
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(logs.save(any(NutritionLog.class))).thenAnswer(call -> call.getArgument(0));

        var created = service.create(userId, request(date));
        assertEquals(date, created.date());
        assertThrows(ConflictException.class, () -> service.create(userId, request(date)));
        verify(logs, times(1)).save(any(NutritionLog.class));
    }

    @Test
    void updatesExistingDateAndRejectsMismatchedPathDate() {
        User user = new User("Athlete", "athlete@example.com");
        NutritionLog existing = new NutritionLog(user, date, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        when(logs.findByUserIdAndLogDate(userId, date)).thenReturn(Optional.of(existing));

        var result = service.update(userId, date, request(date));

        assertEquals(new BigDecimal("1800"), result.calories());
        assertThrows(IllegalArgumentException.class, () -> service.update(userId, date, request(date.plusDays(1))));
    }

    @Test
    void copyPreviousDayUpdatesTargetInsteadOfCreatingDuplicate() {
        User user = new User("Athlete", "athlete@example.com");
        NutritionLog previous = new NutritionLog(user, date.minusDays(1), new BigDecimal("2100"),
                new BigDecimal("120"), new BigDecimal("200"), new BigDecimal("70"), new BigDecimal("30"));
        NutritionLog target = new NutritionLog(user, date, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        when(logs.findByUserIdAndLogDate(userId, date.minusDays(1))).thenReturn(Optional.of(previous));
        when(logs.findByUserIdAndLogDate(userId, date)).thenReturn(Optional.of(target));

        var copied = service.copyPreviousDay(userId, date);

        assertEquals(new BigDecimal("2100"), copied.calories());
        assertEquals(new BigDecimal("30"), copied.fibre());
        verify(logs, never()).save(any(NutritionLog.class));
    }

    @Test
    void missingDailyNutritionReturnsNotFound() {
        when(logs.findByUserIdAndLogDate(userId, date)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.daily(userId, date));
    }

    private EntryRequest request(LocalDate requestedDate) {
        return new EntryRequest(requestedDate, new BigDecimal("1800"), BigDecimal.valueOf(120),
                BigDecimal.valueOf(190), BigDecimal.valueOf(60), BigDecimal.valueOf(25));
    }
}
