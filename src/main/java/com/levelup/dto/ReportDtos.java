package com.levelup.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class ReportDtos {
    private ReportDtos(){}
    public record WeeklyReport(LocalDate weekStart,LocalDate weekEnd,int completedWorkouts,
                               BigDecimal totalVolume,Map<String,BigDecimal> muscleGroupVolume,
                               int newPrs,double adherencePercentage,List<String> insights){}
    public record MonthlyReport(LocalDate monthStart,LocalDate monthEnd,int completedWorkouts,
                                BigDecimal totalVolume,int newPrs,double consistencyPercentage,
                                List<String> exerciseTrends,Long bodyWeightEntries,BigDecimal latestBodyWeight,
                                String bodyWeightUnit){}
    public record PerformanceClassification(String classification,BigDecimal firstEstimatedOneRepMax,
                                            BigDecimal latestEstimatedOneRepMax,int comparableSessions){}
}
