package com.example.todoapp;

import java.util.List;
import lombok.Data;

@Data
public class LabsDashboard {
    private LabsSettings settings;
    private List<LabsRecommendation> recommendations;
    private LabsProfile profile;
    private List<LabsBadge> badges;
    private ProductivityReport weeklyReport;
    private String productiveWeekday;
    private String improvementSuggestion;
    private Todo focusTodo;
}
