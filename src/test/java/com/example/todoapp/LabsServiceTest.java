package com.example.todoapp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LabsServiceTest {

    @Test
    void completionAwardsXpOnlyOnceForTheSameTodo() {
        LabsMapper labsMapper = Mockito.mock(LabsMapper.class);
        TodoMapper todoMapper = Mockito.mock(TodoMapper.class);
        ProductivityService productivityService = Mockito.mock(ProductivityService.class);
        LabsProfile profile = new LabsProfile();
        when(labsMapper.countCompletion(7L)).thenReturn(0, 1);
        when(labsMapper.findProfile()).thenReturn(profile);
        when(labsMapper.countCompletions()).thenReturn(1L);

        LabsService service = new LabsService(labsMapper, todoMapper, productivityService);
        Todo todo = new Todo();
        todo.setId(7L);
        todo.setPriority(1);

        service.recordCompletion(todo);
        service.recordCompletion(todo);

        assertEquals(30, profile.getExperience());
        assertEquals(1, profile.getLevel());
        verify(labsMapper, times(1)).insertCompletion(7L);
        verify(labsMapper).updateProfile(profile);
    }

    @Test
    void invalidFocusDurationsAreResetToSafeDefaults() {
        LabsMapper labsMapper = Mockito.mock(LabsMapper.class);
        LabsService service = new LabsService(labsMapper, Mockito.mock(TodoMapper.class), Mockito.mock(ProductivityService.class));
        LabsSettings settings = new LabsSettings();
        settings.setFocusWorkMinutes(0);
        settings.setFocusBreakMinutes(999);
        when(labsMapper.findSettings()).thenReturn(settings);

        service.saveSettings(settings);

        assertEquals(25, settings.getFocusWorkMinutes());
        assertEquals(5, settings.getFocusBreakMinutes());
        verify(labsMapper).updateSettings(settings);
    }
}
