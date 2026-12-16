package com.levelup.repository;

import java.time.LocalDate;

public interface WorkoutCountByDate {
    LocalDate getWorkoutDate();
    Long getWorkoutCount();
}
