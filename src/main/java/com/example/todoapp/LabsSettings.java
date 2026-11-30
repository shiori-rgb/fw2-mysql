package com.example.todoapp;

import lombok.Data;

@Data
public class LabsSettings {
    private Long id = 1L;
    private Boolean analysisEnabled = false;
    private Boolean focusEnabled = false;
    private Boolean gamificationEnabled = false;
    private Boolean weeklyReviewEnabled = false;
    private Integer focusWorkMinutes = 25;
    private Integer focusBreakMinutes = 5;
}
