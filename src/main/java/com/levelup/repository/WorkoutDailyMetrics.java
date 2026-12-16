package com.levelup.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface WorkoutDailyMetrics {
    LocalDate getWorkoutDate();
    Long getTotalSets();
    Long getTotalRepetitions();
    BigDecimal getTotalVolume();
}
