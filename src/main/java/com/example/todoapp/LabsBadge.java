package com.example.todoapp;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class LabsBadge {
    private Long id;
    private String badgeKey;
    private LocalDateTime earnedAt;
}
