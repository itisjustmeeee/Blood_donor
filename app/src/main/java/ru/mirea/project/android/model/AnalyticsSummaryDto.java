package ru.mirea.project.android.model;

import java.util.Map;

public class AnalyticsSummaryDto {
    public Long total;
    public Long active;
    public Long archived;
    public Long urgentCount;
    public Double averageBloodVolumeGoal;
    public Map<String, Long> byStatus;
    public Map<String, Long> byUrgency;
    public Map<String, Long> byCalculatedPriority;
}
