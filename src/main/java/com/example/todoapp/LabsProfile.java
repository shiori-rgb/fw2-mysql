package com.example.todoapp;

import java.time.LocalDate;
import lombok.Data;

@Data
public class LabsProfile {
    private Long id = 1L;
    private Integer experience = 0;
    private Integer level = 1;
    private Integer streakDays = 0;
    private LocalDate lastCompletedDate;
}
