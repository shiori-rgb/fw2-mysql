package com.example.todoapp;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class LabsSchemaInitializer {
    public LabsSchemaInitializer(JdbcTemplate jdbcTemplate) {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS labs_settings (id BIGINT NOT NULL, analysis_enabled BOOLEAN NOT NULL DEFAULT FALSE, focus_enabled BOOLEAN NOT NULL DEFAULT FALSE, gamification_enabled BOOLEAN NOT NULL DEFAULT FALSE, weekly_review_enabled BOOLEAN NOT NULL DEFAULT FALSE, focus_work_minutes INT NOT NULL DEFAULT 25, focus_break_minutes INT NOT NULL DEFAULT 5, PRIMARY KEY(id))");
        jdbcTemplate.execute("INSERT IGNORE INTO labs_settings (id) VALUES (1)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS labs_profiles (id BIGINT NOT NULL, experience INT NOT NULL DEFAULT 0, level INT NOT NULL DEFAULT 1, streak_days INT NOT NULL DEFAULT 0, last_completed_date DATE NULL, PRIMARY KEY(id))");
        jdbcTemplate.execute("INSERT IGNORE INTO labs_profiles (id) VALUES (1)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS labs_completion_events (todo_id BIGINT NOT NULL, completed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(todo_id), CONSTRAINT fk_labs_completion_todo FOREIGN KEY(todo_id) REFERENCES todos(id) ON DELETE CASCADE)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS labs_badges (id BIGINT NOT NULL AUTO_INCREMENT, badge_key VARCHAR(64) NOT NULL, earned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(id), UNIQUE KEY uk_labs_badges_key (badge_key))");
    }
}
