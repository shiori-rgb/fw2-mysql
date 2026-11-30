package com.example.todoapp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SettingsController {
    private final AppSettingsService service;
    private final DataManagementService dataService;
    private final LabsService labsService;

    public SettingsController(AppSettingsService service, DataManagementService dataService, LabsService labsService) { this.service = service; this.dataService = dataService; this.labsService = labsService; }

    @GetMapping("/settings")
    public String settings(Model model) {
        model.addAttribute("settings", service.get());
        model.addAttribute("dataUsage", dataService.usage());
        model.addAttribute("labsSettings", labsService.settings());
        return "settings";
    }

    @PostMapping("/settings/labs")
    public String saveLabs(@ModelAttribute("labsSettings") LabsSettings settings,
            @RequestParam(name = "analysisEnabled", required = false) List<String> analysisEnabled,
            @RequestParam(name = "focusEnabled", required = false) List<String> focusEnabled,
            @RequestParam(name = "gamificationEnabled", required = false) List<String> gamificationEnabled,
            @RequestParam(name = "weeklyReviewEnabled", required = false) List<String> weeklyReviewEnabled,
            RedirectAttributes redirect) {
        // The form sends a hidden false value plus true when a checkbox is checked.
        // Treat any true value as enabled so the setting cannot revert after saving.
        settings.setAnalysisEnabled(hasTrue(analysisEnabled));
        settings.setFocusEnabled(hasTrue(focusEnabled));
        settings.setGamificationEnabled(hasTrue(gamificationEnabled));
        settings.setWeeklyReviewEnabled(hasTrue(weeklyReviewEnabled));
        labsService.saveSettings(settings);
        redirect.addFlashAttribute("settingsSaved", true);
        return "redirect:/settings#labs";
    }

    private boolean hasTrue(List<String> values) {
        return values != null && values.stream().anyMatch("true"::equalsIgnoreCase);
    }

    @PostMapping("/settings/general")
    public String saveGeneral(@ModelAttribute("settings") AppSettings settings, RedirectAttributes redirect) {
        service.save(settings);
        redirect.addFlashAttribute("settingsSaved", true);
        return "redirect:/settings";
    }

    @GetMapping("/settings/data/export")
    public ResponseEntity<ByteArrayResource> export(@RequestParam(defaultValue = "json") String format) throws IOException {
        boolean csv = "csv".equalsIgnoreCase(format);
        byte[] body = csv ? dataService.exportCsv() : dataService.exportJson(false);
        String ext = csv ? "csv" : "json";
        return download(body, "todos-" + stamp() + "." + ext, csv ? "text/csv;charset=UTF-8" : "application/json;charset=UTF-8");
    }

    @GetMapping("/settings/data/backup")
    public ResponseEntity<ByteArrayResource> backup() throws IOException {
        return download(dataService.exportJson(true), "todo-backup-" + stamp() + ".json", "application/json;charset=UTF-8");
    }

    @PostMapping("/settings/data/import/preview")
    @ResponseBody
    public Map<String, Object> importPreview(@RequestParam MultipartFile file) throws IOException {
        List<Todo> todos = dataService.parseImport(file);
        return Map.of("count", todos.size(), "items", todos.stream().limit(20).map(Todo::getTitle).toList());
    }

    @PostMapping("/settings/data/import")
    public String importData(@RequestParam MultipartFile file, @RequestParam(defaultValue = "skip") String duplicateMode,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {
        try { int count = dataService.importTodos(dataService.parseImport(file), duplicateMode); redirect.addFlashAttribute("dataMessage", count + "件のタスクを取り込みました。"); }
        catch (Exception e) { redirect.addFlashAttribute("dataError", e.getMessage()); }
        return "redirect:/settings#data";
    }

    @PostMapping("/settings/data/restore/preview")
    @ResponseBody
    public Map<String, Object> restorePreview(@RequestParam MultipartFile file) throws IOException { return dataService.previewBackup(file); }

    @PostMapping("/settings/data/restore")
    public String restore(@RequestParam MultipartFile file, org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {
        try { dataService.restore(file); redirect.addFlashAttribute("dataMessage", "バックアップを復元しました。"); }
        catch (Exception e) { redirect.addFlashAttribute("dataError", "復元に失敗しました: " + e.getMessage()); }
        return "redirect:/settings#data";
    }

    @PostMapping("/settings/data/delete/completed")
    public String deleteCompleted(org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) { redirect.addFlashAttribute("dataMessage", dataService.deleteCompleted() + "件の完了済みタスクを削除しました。"); return "redirect:/settings#data"; }
    @PostMapping("/settings/data/delete/completed-before")
    public String deleteCompletedBefore(@RequestParam LocalDate before, org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) { redirect.addFlashAttribute("dataMessage", dataService.deleteCompletedBefore(before) + "件のタスクを削除しました。"); return "redirect:/settings#data"; }
    @PostMapping("/settings/data/delete/all")
    public String deleteAll(org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) { dataService.deleteAll(); redirect.addFlashAttribute("dataMessage", "すべてのタスクを削除しました。"); return "redirect:/settings#data"; }
    @PostMapping("/settings/data/reset")
    public String reset(org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) { dataService.resetAll(); redirect.addFlashAttribute("dataMessage", "アプリのデータと設定を初期化しました。"); return "redirect:/settings#data"; }

    private ResponseEntity<ByteArrayResource> download(byte[] bytes, String filename, String contentType) {
        HttpHeaders headers = new HttpHeaders(); headers.setContentType(MediaType.parseMediaType(contentType));
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).contentLength(bytes.length).body(new ByteArrayResource(bytes));
    }
    private String stamp() { return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")); }
}
