package com.example.todoapp;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LabsMapper {
    LabsSettings findSettings();
    int insertSettings(LabsSettings settings);
    int updateSettings(LabsSettings settings);
    LabsProfile findProfile();
    int insertProfile(LabsProfile profile);
    int updateProfile(LabsProfile profile);
    List<LabsBadge> findBadges();
    int insertBadge(@Param("badgeKey") String badgeKey);
    int countCompletion(@Param("todoId") Long todoId);
    long countCompletions();
    int insertCompletion(@Param("todoId") Long todoId);
    List<LabsSettings> findSettingsForBackup();
    List<LabsProfile> findProfilesForBackup();
    List<LabsBadge> findBadgesForBackup();
    List<Long> findCompletionTodoIds();
    int deleteBadges();
    int deleteCompletions();
    int restoreSettings(LabsSettings settings);
    int restoreProfile(LabsProfile profile);
    int restoreBadge(LabsBadge badge);
    int restoreCompletion(@Param("todoId") Long todoId);
}
