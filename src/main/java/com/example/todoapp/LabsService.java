package com.example.todoapp;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LabsService {
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");
    private static final int XP_PER_LEVEL = 100;
    private final LabsMapper mapper;
    private final TodoMapper todoMapper;
    private final ProductivityService productivityService;

    public LabsService(LabsMapper mapper, TodoMapper todoMapper, ProductivityService productivityService) {
        this.mapper = mapper;
        this.todoMapper = todoMapper;
        this.productivityService = productivityService;
    }

    public LabsSettings settings() {
        LabsSettings settings = mapper.findSettings();
        if (settings == null) { settings = new LabsSettings(); mapper.insertSettings(settings); }
        return settings;
    }

    public void saveSettings(LabsSettings settings) {
        if (settings.getFocusWorkMinutes() == null || settings.getFocusWorkMinutes() < 1 || settings.getFocusWorkMinutes() > 240) settings.setFocusWorkMinutes(25);
        if (settings.getFocusBreakMinutes() == null || settings.getFocusBreakMinutes() < 1 || settings.getFocusBreakMinutes() > 120) settings.setFocusBreakMinutes(5);
        if (settings.getAnalysisEnabled() == null) settings.setAnalysisEnabled(false);
        if (settings.getFocusEnabled() == null) settings.setFocusEnabled(false);
        if (settings.getGamificationEnabled() == null) settings.setGamificationEnabled(false);
        if (settings.getWeeklyReviewEnabled() == null) settings.setWeeklyReviewEnabled(false);
        if (mapper.findSettings() == null) mapper.insertSettings(settings); else mapper.updateSettings(settings);
    }

    public LabsDashboard dashboard(Long focusTodoId) {
        LabsDashboard dashboard = new LabsDashboard();
        dashboard.setSettings(settings());
        dashboard.setRecommendations(recommendations());
        dashboard.setProfile(profile());
        dashboard.setBadges(mapper.findBadges());
        LocalDate today = LocalDate.now(TOKYO);
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1L);
        ProductivityReport report = productivityService.report(monday, monday.plusDays(6), null, null, "day");
        dashboard.setWeeklyReport(report);
        dashboard.setProductiveWeekday(report.getWeekdayMinutes().stream().max(Comparator.comparing(ProductivityReport.NamedValue::value)).map(ProductivityReport.NamedValue::label).orElse("データなし"));
        dashboard.setImprovementSuggestion(suggestion(report));
        if (focusTodoId != null) dashboard.setFocusTodo(todoMapper.findById(focusTodoId));
        return dashboard;
    }

    public LabsProfile profile() {
        LabsProfile profile = mapper.findProfile();
        if (profile == null) { profile = new LabsProfile(); mapper.insertProfile(profile); }
        return profile;
    }

    public int experienceToNextLevel(LabsProfile p) { return XP_PER_LEVEL - (p.getExperience() % XP_PER_LEVEL); }
    public int experienceProgress(LabsProfile p) { return p.getExperience() % XP_PER_LEVEL; }

    public List<LabsRecommendation> recommendations() {
        LocalDate today = LocalDate.now(TOKYO);
        List<Todo> todos = todoMapper.search("", "", "asc", null, null, false, false, null, null, false);
        return todos.stream().map(todo -> recommendation(todo, today)).sorted(Comparator.comparingInt(LabsRecommendation::getScore).reversed()).limit(5).toList();
    }

    private LabsRecommendation recommendation(Todo todo, LocalDate today) {
        int score = 0; List<String> reasons = new ArrayList<>();
        if (todo.getPriority() != null) { int points = todo.getPriority() == 1 ? 40 : todo.getPriority() == 2 ? 25 : 10; score += points; reasons.add("優先度が" + (todo.getPriority() == 1 ? "高い" : todo.getPriority() == 2 ? "中" : "低い")); }
        if (todo.getDueDate() != null) {
            long days = ChronoUnit.DAYS.between(today, todo.getDueDate());
            if (days < 0) { score += (int)Math.min(60, 30 + Math.abs(days) * 10); reasons.add(Math.abs(days) + "日期限を超過"); }
            else if (days == 0) { score += 45; reasons.add("今日が期限"); }
            else if (days <= 3) { score += 25; reasons.add("期限が近い"); }
        }
        if (todo.getCreatedAt() != null) { long age = ChronoUnit.DAYS.between(todo.getCreatedAt().toLocalDate(), today); if (age >= 3) { score += (int)Math.min(20, age); reasons.add("未完了の期間が長い"); } }
        if (todo.getPlannedMinutes() != null && todo.getPlannedMinutes() > 0) reasons.add("予定作業時間" + todo.getPlannedMinutes() + "分");
        if (reasons.isEmpty()) reasons.add("未完了タスクから選定");
        LabsRecommendation r = new LabsRecommendation(); r.setTodo(todo); r.setScore(score); r.setReasons(reasons); return r;
    }

    @Transactional
    public void recordCompletion(Todo todo) {
        if (todo == null || todo.getId() == null || mapper.countCompletion(todo.getId()) > 0) return;
        mapper.insertCompletion(todo.getId());
        LabsProfile p = profile(); LocalDate today = LocalDate.now(TOKYO);
        int xp = todo.getPriority() == null ? 10 : todo.getPriority() == 1 ? 30 : todo.getPriority() == 2 ? 20 : 10;
        if (p.getLastCompletedDate() == null) p.setStreakDays(1);
        else if (p.getLastCompletedDate().equals(today.minusDays(1))) p.setStreakDays(p.getStreakDays() + 1);
        else if (!p.getLastCompletedDate().equals(today)) p.setStreakDays(1);
        if (p.getLastCompletedDate() == null || !p.getLastCompletedDate().equals(today)) p.setLastCompletedDate(today);
        p.setExperience(p.getExperience() + xp); p.setLevel(p.getExperience() / XP_PER_LEVEL + 1); mapper.updateProfile(p);
        long completions = mapper.countCompletions();
        if (completions >= 1) mapper.insertBadge("first_completion");
        if (completions >= 5) mapper.insertBadge("five_completions");
        if (p.getStreakDays() >= 7) mapper.insertBadge("seven_day_streak");
    }

    private String suggestion(ProductivityReport r) {
        if (r.getTotalCount() == 0) return "今週のデータがありません。小さなタスクを1件登録して始めましょう。";
        if (r.getCompletionRate() != null && r.getCompletionRate() < 60) return "期限の近いタスクを少数に絞り、予定作業時間を設定して取り組みましょう。";
        if (r.getActualMinutes() != null && r.getActualMinutes() < 60) return "短い集中時間を設定して、作業時間の記録を増やしましょう。";
        return "現在のペースを維持し、優先度の高いタスクから着手しましょう。";
    }
}
