package com.example.todoapp;

import java.util.List;
import lombok.Data;

@Data
public class LabsRecommendation {
    private Todo todo;
    private int score;
    private List<String> reasons;
}
