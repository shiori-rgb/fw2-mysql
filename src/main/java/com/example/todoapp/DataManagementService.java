package com.example.todoapp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class DataManagementService {
    private static final String BACKUP_VERSION = "1.0";
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String[] CSV_HEADERS = { "id", "title", "detail", "category", "priority", "dueDate",
            "scheduledDate", "plannedStartTime", "plannedEndTime", "plannedMinutes", "actualSeconds", "timerStatus",
            "scheduleChangeCount", "projectId", "sectionId", "completed", "completedAt", "deletedAt", "pinned",
            "createdAt", "updatedAt" };

    private final TodoMapper todoMapper;
    private final ProjectMapper projectMapper;
    private final AutomationRuleMapper ruleMapper;
    private final AppSettingsService settingsService;
    private final LabsMapper labsMapper;
    private final ObjectMapper objectMapper;
    private volatile LocalDateTime lastBackupAt;
    private volatile byte[] lastSafetyBackup;

    public DataManagementService(TodoMapper todoMapper, ProjectMapper projectMapper, AutomationRuleMapper ruleMapper,
            AppSettingsService settingsService, LabsMapper labsMapper) {
        this.todoMapper = todoMapper;
        this.projectMapper = projectMapper;
        this.ruleMapper = ruleMapper;
        this.settingsService = settingsService;
        this.labsMapper = labsMapper;
        this.objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    public Map<String, Object> usage() {
        List<Todo> todos = todoMapper.findAllForData().stream().filter(t -> t.getDeletedAt() == null).toList();
        return Map.of("totalTodos", todos.size(), "completedTodos", todos.stream().filter(t -> Boolean.TRUE.equals(t.getCompleted())).count(),
                "openTodos", todos.stream().filter(t -> !Boolean.TRUE.equals(t.getCompleted())).count(),
                "categories", todos.stream().map(Todo::getCategory).filter(Objects::nonNull).distinct().count(),
                "tags", 0, "lastBackupAt", lastBackupAt == null ? "" : lastBackupAt.format(DISPLAY_TIME));
    }

    public byte[] exportCsv() {
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append(String.join(",", CSV_HEADERS)).append("\r\n");
        for (Todo todo : todoMapper.findAllForData()) {
            List<String> values = new ArrayList<>();
            values.add(String.valueOf(todo.getId())); values.add(todo.getTitle()); values.add(todo.getDetail());
            values.add(todo.getCategory()); values.add(String.valueOf(todo.getPriority())); values.add(string(todo.getDueDate()));
            values.add(string(todo.getScheduledDate())); values.add(string(todo.getPlannedStartTime())); values.add(string(todo.getPlannedEndTime()));
            values.add(String.valueOf(todo.getPlannedMinutes())); values.add(String.valueOf(todo.getActualSeconds())); values.add(todo.getTimerStatus());
            values.add(String.valueOf(todo.getScheduleChangeCount())); values.add(String.valueOf(todo.getProjectId())); values.add(String.valueOf(todo.getSectionId()));
            values.add(String.valueOf(todo.getCompleted())); values.add(string(todo.getCompletedAt())); values.add(string(todo.getDeletedAt()));
            values.add(String.valueOf(todo.getPinned())); values.add(string(todo.getCreatedAt())); values.add(string(todo.getUpdatedAt()));
            csv.append(values.stream().map(this::csvCell).collect(Collectors.joining(","))).append("\r\n");
        }
        lastBackupAt = LocalDateTime.now();
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportJson(boolean backup) throws IOException {
        Map<String, Object> data = backup ? backupData() : Map.of("version", BACKUP_VERSION, "createdAt", LocalDateTime.now(),
                "todos", todoMapper.findAllForData());
        lastBackupAt = LocalDateTime.now();
        return objectMapper.writeValueAsBytes(data);
    }

    public Map<String, Object> previewBackup(MultipartFile file) throws IOException {
        JsonNode root = objectMapper.readTree(file.getInputStream());
        if (root == null || !root.isObject() || !BACKUP_VERSION.equals(root.path("version").asText())) {
            throw new IllegalArgumentException("対応していないバックアップファイルです。");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("version", root.path("version").asText());
        result.put("createdAt", root.path("createdAt").asText());
        result.put("todos", root.path("todos").size()); result.put("projects", root.path("projects").size());
        result.put("sections", root.path("sections").size()); result.put("automationRules", root.path("automationRules").size());
        result.put("settings", root.has("settings") ? 1 : 0);
        return result;
    }

    private Map<String, Object> backupData() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("version", BACKUP_VERSION); data.put("createdAt", LocalDateTime.now());
        data.put("todos", todoMapper.findAllForData()); data.put("projects", projectMapper.findAllForData());
        data.put("sections", projectMapper.findAllSectionsForData()); data.put("settings", settingsService.get());
        data.put("automationRules", ruleMapper.findAllForData());
        data.put("labsSettings", labsMapper.findSettingsForBackup()); data.put("labsProfiles", labsMapper.findProfilesForBackup());
        data.put("labsBadges", labsMapper.findBadgesForBackup()); data.put("labsCompletionTodoIds", labsMapper.findCompletionTodoIds());
        return data;
    }

    public List<Todo> parseImport(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("ファイルが空です。");
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (name.endsWith(".csv")) return parseCsv(file);
        if (name.endsWith(".json")) return parseJson(file);
        throw new IllegalArgumentException("CSVまたはJSONファイルを選択してください。");
    }

    private List<Todo> parseJson(MultipartFile file) throws IOException {
        JsonNode root = objectMapper.readTree(file.getInputStream());
        JsonNode todos = root.isArray() ? root : root.get("todos");
        if (todos == null || !todos.isArray()) throw new IllegalArgumentException("Todoデータを含むJSONではありません。");
        List<Todo> result = new ArrayList<>();
        for (JsonNode node : todos) result.add(validate(objectMapper.treeToValue(node, Todo.class)));
        return result;
    }

    private List<Todo> parseCsv(MultipartFile file) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header != null && header.startsWith("\uFEFF")) header = header.substring(1);
            if (header == null || !header.contains("title") || !header.contains("category")) throw new IllegalArgumentException("CSVの見出しが正しくありません。");
            List<Todo> result = new ArrayList<>(); String line;
            while ((line = reader.readLine()) != null) { if (line.isBlank()) continue; result.add(validate(csvTodo(parseCsvLine(line)))); }
            return result;
        }
    }

    private Todo csvTodo(List<String> v) {
        Todo t = new Todo(); t.setId(longValue(v, 0)); t.setTitle(value(v, 1)); t.setDetail(value(v, 2)); t.setCategory(value(v, 3));
        t.setPriority(intValue(v, 4, 2)); t.setDueDate(date(value(v, 5))); t.setScheduledDate(date(value(v, 6)));
        t.setPlannedMinutes(intValue(v, 9, null)); t.setActualSeconds(intValue(v, 10, 0)); t.setTimerStatus(value(v, 11));
        t.setScheduleChangeCount(intValue(v, 12, 0)); t.setProjectId(longValue(v, 13)); t.setSectionId(longValue(v, 14));
        t.setCompleted(Boolean.parseBoolean(value(v, 15))); t.setCompletedAt(dateTime(value(v, 16))); t.setDeletedAt(dateTime(value(v, 17)));
        t.setPinned(Boolean.parseBoolean(value(v, 18))); t.setCreatedAt(dateTime(value(v, 19))); t.setUpdatedAt(dateTime(value(v, 20))); return t;
    }

    private Todo validate(Todo t) {
        if (t == null || t.getTitle() == null || t.getTitle().isBlank()) throw new IllegalArgumentException("タスク名が空のデータがあります。");
        if (t.getCategory() == null || t.getCategory().isBlank()) throw new IllegalArgumentException("カテゴリが空のデータがあります。");
        if (t.getPriority() == null || t.getPriority() < 1 || t.getPriority() > 3) throw new IllegalArgumentException("優先度は1〜3で指定してください。");
        return t;
    }

    @Transactional
    public int importTodos(List<Todo> incoming, String duplicateMode) {
        List<Todo> existing = todoMapper.findAllForData(); int count = 0;
        for (Todo incomingTodo : incoming) {
            Todo duplicate = existing.stream().filter(e -> sameTask(e, incomingTodo)).findFirst().orElse(null);
            if (duplicate != null && "skip".equals(duplicateMode)) continue;
            if (duplicate != null && "overwrite".equals(duplicateMode)) { incomingTodo.setId(duplicate.getId()); todoMapper.updateForRestore(incomingTodo); }
            else { incomingTodo.setId(null); todoMapper.insert(incomingTodo); }
            count++;
        }
        return count;
    }

    @Transactional
    public void restore(MultipartFile file) throws IOException {
        Map<?, ?> root = objectMapper.readValue(file.getInputStream(), Map.class);
        if (!BACKUP_VERSION.equals(String.valueOf(root.get("version")))) throw new IllegalArgumentException("対応していないバックアップバージョンです。");
        lastSafetyBackup = objectMapper.writeValueAsBytes(backupData());
        // The transaction rolls all changes back if any table fails during restoration.
        ruleMapper.deleteAllRuns(); ruleMapper.deleteAllRules(); labsMapper.deleteBadges(); labsMapper.deleteCompletions(); todoMapper.deleteAllData(); projectMapper.deleteAllSections(); projectMapper.deleteAllProjects();
        for (JsonNode n : objectMapper.valueToTree(root.get("projects"))) projectMapper.insertForRestore(objectMapper.treeToValue(n, Project.class));
        for (JsonNode n : objectMapper.valueToTree(root.get("sections"))) projectMapper.insertSectionForRestore(objectMapper.treeToValue(n, ProjectSection.class));
        for (JsonNode n : objectMapper.valueToTree(root.get("todos"))) todoMapper.insertForRestore(objectMapper.treeToValue(n, Todo.class));
        if (root.get("settings") != null) settingsService.save(objectMapper.convertValue(root.get("settings"), AppSettings.class));
        for (JsonNode n : objectMapper.valueToTree(root.get("automationRules"))) ruleMapper.insertForRestore(objectMapper.treeToValue(n, AutomationRule.class));
        for (JsonNode n : arrayNode(root.get("labsSettings"))) labsMapper.restoreSettings(objectMapper.treeToValue(n, LabsSettings.class));
        for (JsonNode n : arrayNode(root.get("labsProfiles"))) labsMapper.restoreProfile(objectMapper.treeToValue(n, LabsProfile.class));
        for (JsonNode n : arrayNode(root.get("labsBadges"))) labsMapper.restoreBadge(objectMapper.treeToValue(n, LabsBadge.class));
        for (JsonNode n : arrayNode(root.get("labsCompletionTodoIds"))) labsMapper.restoreCompletion(n.asLong());
        lastBackupAt = LocalDateTime.now();
    }

    @Transactional public int deleteCompleted() { return todoMapper.deleteCompleted(); }
    @Transactional public int deleteCompletedBefore(LocalDate before) { return todoMapper.deleteCompletedBefore(before); }
    @Transactional public void deleteAll() { todoMapper.deleteAllData(); }
    @Transactional public void resetAll() { ruleMapper.deleteAllRuns(); ruleMapper.deleteAllRules(); labsMapper.deleteBadges(); labsMapper.deleteCompletions(); todoMapper.deleteAllData(); projectMapper.deleteAllSections(); projectMapper.deleteAllProjects(); settingsService.save(new AppSettings()); }

    private boolean sameTask(Todo a, Todo b) { return Objects.equals(a.getTitle(), b.getTitle()) && Objects.equals(a.getCategory(), b.getCategory()) && Objects.equals(a.getDueDate(), b.getDueDate()); }
    private String csvCell(String s) { String v = s == null || "null".equals(s) ? "" : s; return "\"" + v.replace("\"", "\"\"") + "\""; }
    private String string(Object o) { return o == null ? null : o.toString(); }
    private String value(List<String> v, int i) { return i < v.size() && !v.get(i).isBlank() ? v.get(i) : null; }
    private Integer intValue(List<String> v, int i, Integer d) { try { return value(v, i) == null ? d : Integer.valueOf(value(v, i)); } catch (NumberFormatException e) { throw new IllegalArgumentException("数値項目が不正です。"); } }
    private Long longValue(List<String> v, int i) { try { return value(v, i) == null ? null : Long.valueOf(value(v, i)); } catch (NumberFormatException e) { throw new IllegalArgumentException("ID項目が不正です。"); } }
    private LocalDate date(String s) { return s == null ? null : LocalDate.parse(s); }
    private LocalDateTime dateTime(String s) { return s == null ? null : LocalDateTime.parse(s); }
    private JsonNode arrayNode(Object value) {
        JsonNode node = objectMapper.valueToTree(value);
        return node == null || node.isNull() || !node.isArray() ? objectMapper.createArrayNode() : node;
    }
    private List<String> parseCsvLine(String line) { List<String> out = new ArrayList<>(); StringBuilder b = new StringBuilder(); boolean q = false; for (int i=0;i<line.length();i++) { char c=line.charAt(i); if(c=='\"' && i+1<line.length() && line.charAt(i+1)=='\"'){b.append('\"');i++;} else if(c=='\"') q=!q; else if(c==','&&!q){out.add(b.toString());b.setLength(0);} else b.append(c); } out.add(b.toString()); return out; }
}
