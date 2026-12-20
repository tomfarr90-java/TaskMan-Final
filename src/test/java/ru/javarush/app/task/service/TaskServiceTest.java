package ru.javarush.app.task.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import ru.javarush.app.common.exception.TaskNotFoundException;
import ru.javarush.app.security.user.CurrentUserProvider;
import ru.javarush.app.task.dto.TaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;

import ru.javarush.app.task.dto.TaskStatsResponseDTO;
import ru.javarush.app.task.entity.Task;
import ru.javarush.app.task.entity.TaskStatus;
import ru.javarush.app.task.mapper.TaskMapper;
import ru.javarush.app.task.repository.TaskRepository;
import ru.javarush.app.user.entity.Role;
import ru.javarush.app.user.entity.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private TaskService taskService;

    private User regularUser;
    private User otherUser;
    private Task userTask;

    @BeforeEach
    void setUp() {
        regularUser = new User("Иван", "ivan@mail.ru", "hash");
        ReflectionTestUtils.setField(regularUser, "id", 1L);
        ReflectionTestUtils.setField(regularUser, "role", Role.ROLE_USER);

        otherUser = new User("Анна", "anna@mail.ru", "hash");
        ReflectionTestUtils.setField(otherUser, "id", 2L);
        ReflectionTestUtils.setField(otherUser, "role", Role.ROLE_USER);

        userTask = new Task();
        ReflectionTestUtils.setField(userTask, "id", 10L);
        userTask.setUser(regularUser);
        userTask.setTitle("Тестовая задача");
    }

    @Test
    void addTask_ShouldAssignCurrentUserAndSave() {
        TaskRequestDTO request = new TaskRequestDTO("Новая задача", "Описание", LocalDate.now().plusDays(1));
        Task mappedTask = new Task();
        TaskResponseDTO expectedResponse = mock(TaskResponseDTO.class);

        when(taskMapper.toEntity(request)).thenReturn(mappedTask);
        when(currentUserProvider.getCurrentUser()).thenReturn(regularUser);
        when(taskRepository.save(mappedTask)).thenReturn(mappedTask);
        when(taskMapper.toResponseDto(mappedTask)).thenReturn(expectedResponse);

        TaskResponseDTO result = taskService.addTask(request);

        assertEquals(expectedResponse, result);
        assertEquals(regularUser, mappedTask.getUser());
        verify(taskRepository).save(mappedTask);
    }

    @Test
    void getAllTasks_AsRegularUser_ShouldFilterByCurrentUserId() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Task> taskPage = new PageImpl<>(List.of(userTask));

        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(currentUserProvider.getCurrentUserId()).thenReturn(1L);
        when(taskRepository.findAllWithFilters(eq(1L), any(), any(), any(), eq(pageable))).thenReturn(taskPage);

        taskService.getAllTasks(null, null, null, pageable);

        verify(taskRepository).findAllWithFilters(1L, null, null, null, pageable);
    }

    @Test
    void getAllTasks_AsAdmin_ShouldPassNullUserId() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Task> taskPage = new PageImpl<>(List.of(userTask));

        when(currentUserProvider.isAdmin()).thenReturn(true);
        when(taskRepository.findAllWithFilters(isNull(), any(), any(), any(), eq(pageable))).thenReturn(taskPage);

        taskService.getAllTasks(null, null, null, pageable);

        verify(taskRepository).findAllWithFilters(null, null, null, null, pageable);
        verify(currentUserProvider, never()).getCurrentUserId();
    }

    @Test
    void getTaskById_WhenUserIsNotOwnerAndNotAdmin_ShouldThrowAccessDenied() {
        when(taskRepository.findById(10L)).thenReturn(Optional.of(userTask));
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(currentUserProvider.getCurrentUserId()).thenReturn(2L); // другой пользователь

        assertThrows(AccessDeniedException.class, () -> taskService.getTaskById(10L));
    }

    @Test
    void getTaskById_WhenUserIsAdmin_ShouldAllowAccessToAnyTask() {
        TaskResponseDTO expectedDto = mock(TaskResponseDTO.class);
        when(taskRepository.findById(10L)).thenReturn(Optional.of(userTask));
        when(currentUserProvider.isAdmin()).thenReturn(true);
        when(taskMapper.toResponseDto(userTask)).thenReturn(expectedDto);

        TaskResponseDTO result = taskService.getTaskById(10L);

        assertEquals(expectedDto, result);
    }

    @Test
    void deleteTask_WhenTaskNotFound_ShouldThrowTaskNotFoundException() {
        when(taskRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskService.deleteTask(999L));
        verify(taskRepository, never()).delete(any());
    }

    @Test
    void getTaskStatistics_ShouldAggregateAllCounts() {
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(currentUserProvider.getCurrentUserId()).thenReturn(1L);

        when(taskRepository.countTasks(eq(1L), isNull(), isNull())).thenReturn(10L);
        when(taskRepository.countTasks(eq(1L), eq(TaskStatus.NEW), isNull())).thenReturn(3L);
        when(taskRepository.countTasks(eq(1L), eq(TaskStatus.IN_PROGRESS), isNull())).thenReturn(2L);
        when(taskRepository.countTasks(eq(1L), eq(TaskStatus.ON_HOLD), isNull())).thenReturn(1L);
        when(taskRepository.countTasks(eq(1L), eq(TaskStatus.COMPLETED), isNull())).thenReturn(3L);
        when(taskRepository.countTasks(eq(1L), eq(TaskStatus.CANCELLED), isNull())).thenReturn(1L);
        when(taskRepository.countTasks(eq(1L), eq(TaskStatus.COMPLETED), any(LocalDateTime.class))).thenReturn(2L);

        TaskStatsResponseDTO stats = taskService.getTaskStatistics();

        assertEquals(10L, stats.totalTasks());
        assertEquals(3L, stats.newTasks());
        assertEquals(3L, stats.completedTasks());
        assertEquals(2L, stats.completedLast7Days());
    }
}