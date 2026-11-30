package com.example.todoapp;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LabsController {
    private final LabsService labsService;
    public LabsController(LabsService labsService) { this.labsService = labsService; }

    @GetMapping("/labs")
    public String labs(@RequestParam(required = false) Long focusTodoId, Model model) {
        LabsDashboard dashboard = labsService.dashboard(focusTodoId);
        if (!Boolean.TRUE.equals(dashboard.getSettings().getAnalysisEnabled())
                && !Boolean.TRUE.equals(dashboard.getSettings().getFocusEnabled())
                && !Boolean.TRUE.equals(dashboard.getSettings().getGamificationEnabled())
                && !Boolean.TRUE.equals(dashboard.getSettings().getWeeklyReviewEnabled())) return "redirect:/settings#labs";
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("profileProgress", labsService.experienceProgress(dashboard.getProfile()));
        model.addAttribute("nextLevelXp", labsService.experienceToNextLevel(dashboard.getProfile()));
        return "labs";
    }
}
