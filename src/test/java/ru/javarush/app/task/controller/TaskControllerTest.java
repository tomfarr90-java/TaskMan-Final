package ru.javarush.app.task.controller;


import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.javarush.app.common.exception.InvalidTaskStatusException;
import ru.javarush.app.common.exception.TaskNotFoundException;
import ru.javarush.app.security.jwt.service.JwtService;
import ru.javarush.app.security.user.CustomUserDetailService;
import ru.javarush.app.task.contoller.TaskController;
import ru.javarush.app.task.dto.TaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;
import ru.javarush.app.task.dto.TaskStatsResponseDTO;
import ru.javarush.app.task.dto.TaskStatusUpdateDto;
import ru.javarush.app.task.entity.TaskStatus;
import ru.javarush.app.task.service.TaskService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;

    @DisplayName("Статический метод для валидации полей TaskRequestDto")
    static Stream<Arguments> invalidTaskRequests() {
        TaskRequestDTO request1 = new TaskRequestDTO(" ", "описание", LocalDate.now().plusDays(5));
        TaskRequestDTO request2 = new TaskRequestDTO("a".repeat(101), null, LocalDate.now().plusDays(4));
        TaskRequestDTO request3 = new TaskRequestDTO("Заголовок3", "a".repeat(256), LocalDate.now().plusDays(3));
        TaskRequestDTO request4 = new TaskRequestDTO("Заголовок4", "", LocalDate.now().minusDays(1));
        TaskRequestDTO request5 = new TaskRequestDTO("Заголовок5", null, null);
        return Stream.of(
                Arguments.of(request1, "title: Название задачи не может быть пустым"),
                Arguments.of(request2, "title: Название не должно превышать 100 символов"),
                Arguments.of(request3, "description: Описание не должно превышать 255 символов"),
                Arguments.of(request4, "dueDate: Дедлайн не может быть в прошлом"),
                Arguments.of(request5, "dueDate: Дедлайн обязателен для заполнения")
        );
    }

    @Test
    void shouldCreateTask() throws Exception {
        LocalDate dueDate = LocalDate.now().plusDays(5);
        TaskRequestDTO requestDTO = new TaskRequestDTO("Задача 1", "Описание", dueDate);
        TaskResponseDTO responseDTO = new TaskResponseDTO(1L, "Задача 1", "Описание", dueDate, TaskStatus.NEW, false, LocalDateTime.of(2026, 1, 1, 12, 0), null);

        when(taskService.addTask(requestDTO)).thenReturn(responseDTO);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Задача 1"))
                .andExpect(jsonPath("$.description").value("Описание"))
                .andExpect(jsonPath("$.dueDate").value(dueDate.toString()))
                .andExpect(jsonPath("$.status").value(TaskStatus.NEW.name()))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.completedAt").value(nullValue()));
        verify(taskService).addTask(requestDTO);
    }

    @ParameterizedTest
    @MethodSource("invalidTaskRequests")
    void shouldReturnValidationErrorWhenCreatingATask(TaskRequestDTO invalidRequest, String expectedMessage) throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(expectedMessage))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verifyNoInteractions(taskService);
    }

    @Test
    void shouldReturnAllTasks() throws Exception {
        List<TaskResponseDTO> list = List.of(
                new TaskResponseDTO(
                        1L, "Задача 1", "1-ая задача", LocalDate.of(2026, 12, 20), TaskStatus.NEW, false, LocalDateTime.of(2026, 12, 16, 10, 0), null),
                new TaskResponseDTO(
                        2L, "Задача 2", null, LocalDate.of(2026, 12, 20), TaskStatus.IN_PROGRESS, false, LocalDateTime.of(2026, 12, 16, 10, 0), null));
        Page<TaskResponseDTO> page = new PageImpl<>(list);

        when(taskService.getAllTasks(isNull(), isNull(), isNull(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(list.size()))
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].title").value("Задача 1"))
                .andExpect(jsonPath("$.content[0].description").value("1-ая задача"))
                .andExpect(jsonPath("$.content[0].dueDate").value(LocalDate.of(2026, 12, 20).toString()))
                .andExpect(jsonPath("$.content[0].status").value(TaskStatus.NEW.name()))
                .andExpect(jsonPath("$.content[0].overdue").value(false))
                .andExpect(jsonPath("$.content[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.content[0].completedAt").value(nullValue()))

                .andExpect(jsonPath("$.content[1].id").value(2L))
                .andExpect(jsonPath("$.content[1].title").value("Задача 2"))
                .andExpect(jsonPath("$.content[1].description").value(nullValue()))
                .andExpect(jsonPath("$.content[1].dueDate").value(LocalDate.of(2026, 12, 20).toString()))
                .andExpect(jsonPath("$.content[1].status").value(TaskStatus.IN_PROGRESS.name()))
                .andExpect(jsonPath("$.content[1].overdue").value(false))
                .andExpect(jsonPath("$.content[1].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.content[1].completedAt").value(nullValue()));
        verify(taskService).getAllTasks(isNull(), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void shouldReturnAllTasksByStatus() throws Exception {
        TaskStatus status = TaskStatus.NEW;
        List<TaskResponseDTO> list = List.of(
                new TaskResponseDTO(
                        1L, "Задача 1", "1-ая задача", LocalDate.of(2026, 12, 20), status, false, LocalDateTime.of(2026, 12, 12, 10, 0), null));
        Page<TaskResponseDTO> page = new PageImpl<>(list);

        when(taskService.getAllTasks(eq(status), isNull(), isNull(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/tasks")
                        .param("status", status.name()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(list.size()))
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].title").value("Задача 1"))
                .andExpect(jsonPath("$.content[0].description").value("1-ая задача"))
                .andExpect(jsonPath("$.content[0].dueDate").value(LocalDate.of(2026, 12, 20).toString()))
                .andExpect(jsonPath("$.content[0].status").value(TaskStatus.NEW.name()))
                .andExpect(jsonPath("$.content[0].overdue").value(false))
                .andExpect(jsonPath("$.content[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.content[0].completedAt").value(nullValue()));
        verify(taskService).getAllTasks(eq(status), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void shouldReturnAllTasksByDueDateRange() throws Exception {
        LocalDate from = LocalDate.of(2026, 12, 17);
        LocalDate to = LocalDate.of(2026, 12, 31);

        List<TaskResponseDTO> list = List.of(
                new TaskResponseDTO(
                        1L, "Задача 1", "1-ая задача", LocalDate.of(2026, 12, 18), TaskStatus.NEW, false, LocalDateTime.of(2026, 12, 16, 10, 0), null),
                new TaskResponseDTO(
                        2L, "Задача 2", null, LocalDate.of(2027, 1, 30), TaskStatus.IN_PROGRESS, false, LocalDateTime.of(2026, 12, 16, 10, 0), null));
        Page<TaskResponseDTO> page = new PageImpl<>(list);

        when(taskService.getAllTasks(isNull(), eq(from), eq(to), any(Pageable.class))).thenReturn(page);
        mockMvc.perform(get("/api/tasks")
                        .param("dueDateFrom", from.toString()).param("dueDateTo", to.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(list.size()))
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].title").value("Задача 1"))
                .andExpect(jsonPath("$.content[0].description").value("1-ая задача"))
                .andExpect(jsonPath("$.content[0].dueDate").value("2026-12-18"))
                .andExpect(jsonPath("$.content[0].status").value("NEW"))
                .andExpect(jsonPath("$.content[0].overdue").value(false))
                .andExpect(jsonPath("$.content[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.content[0].completedAt").value(nullValue()));
        verify(taskService).getAllTasks(isNull(), eq(from), eq(to), any(Pageable.class));
    }

    @Test
    void shouldReturnBadRequestWhenStatusInvalid() throws Exception {
        mockMvc.perform(get("/api/tasks")
                        .param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Некорректное значение 'UNKNOWN' для параметра 'status'"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verifyNoInteractions(taskService);
    }

    @Test
    void shouldReturnTaskById() throws Exception {
        Long taskId = 1L;
        TaskResponseDTO responseDTO = new TaskResponseDTO(
                1L, "Задача 1", "1-ая задача", LocalDate.of(2026, 12, 15), TaskStatus.NEW, false, LocalDateTime.of(2026, 12, 12, 10, 0), null);

        when(taskService.getTaskById(taskId)).thenReturn(responseDTO);

        mockMvc.perform(get("/api/tasks/{id}", taskId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("Задача 1"))
                .andExpect(jsonPath("$.description").value("1-ая задача"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-15"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.completedAt").value(nullValue()));
        verify(taskService).getTaskById(taskId);
    }

    @Test
    void shouldReturnBadRequestWhenIdIsNotPositive() throws Exception {
        mockMvc.perform(get("/api/tasks/{id}", -1L))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verifyNoInteractions(taskService);
    }

    @Test
    void shouldThrowTaskNotFoundExceptionWhenTaskNotExist() throws Exception {
        Long taskId = 999L;

        when(taskService.getTaskById(taskId)).thenThrow(new TaskNotFoundException("Задача с id: " + taskId + " не найдена"));
        mockMvc.perform(get("/api/tasks/{id}", taskId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Задача с id: " + taskId + " не найдена"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verify(taskService).getTaskById(taskId);
    }

    @Test
    void shouldReturnBadRequestWhenArgumentIsInvalid() throws Exception {
        mockMvc.perform(get("/api/tasks/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Некорректное значение 'abc' для параметра 'id'"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verifyNoInteractions(taskService);
    }

    @Test
    void shouldUpdateTask() throws Exception {
        Long taskId = 1L;
        LocalDate dueDate = LocalDate.now().plusDays(5);
        TaskRequestDTO requestDTO = new TaskRequestDTO("Задача", "описание", dueDate);
        TaskResponseDTO responseDTO = new TaskResponseDTO(
                1L, "Задача 1", "1-ая задача", LocalDate.of(2026, 12, 20), TaskStatus.NEW, false, LocalDateTime.of(2026, 12, 10, 10, 0), null);

        when(taskService.updateTask(taskId, requestDTO)).thenReturn(responseDTO);

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Задача 1"))
                .andExpect(jsonPath("$.description").value("1-ая задача"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-20"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.completedAt").value(nullValue()));
        verify(taskService).updateTask(taskId, requestDTO);
    }

    @ParameterizedTest
    @MethodSource("invalidTaskRequests")
    void shouldReturnAValidationErrorWhenUpdateTask(TaskRequestDTO invalidRequest, String expectedMessage) throws Exception {
        mockMvc.perform(put("/api/tasks/{id}", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(expectedMessage))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verifyNoInteractions(taskService);
    }

    @Test
    void shouldThrowTaskNotFoundExceptionWhenUpdateTask() throws Exception {
        Long taskId = 99L;
        LocalDate dueDate = LocalDate.now().plusDays(5);
        TaskRequestDTO requestDTO = new TaskRequestDTO("Задача", "описание", dueDate);

        when(taskService.updateTask(taskId, requestDTO)).thenThrow(new TaskNotFoundException("Задача с id: " + taskId + " не найдена"));

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Задача с id: " + taskId + " не найдена"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verify(taskService).updateTask(taskId, requestDTO);
    }

    @Test
    void shouldThrowInvalidTaskExceptionWhenUpdateTask() throws Exception {
        Long taskId = 1L;
        LocalDate dueDate = LocalDate.now().plusDays(5);
        TaskRequestDTO requestDTO = new TaskRequestDTO("Задача", "описание", dueDate);

        when(taskService.updateTask(taskId, requestDTO))
                .thenThrow(new InvalidTaskStatusException("Нельзя редактировать задачу в статусе " + TaskStatus.COMPLETED));

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Нельзя редактировать задачу в статусе " + TaskStatus.COMPLETED))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verify(taskService).updateTask(taskId, requestDTO);
    }

    @Test
    void shouldUpdateTaskStatus() throws Exception {
        Long taskId = 1L;
        TaskStatusUpdateDto updatedStatus = new TaskStatusUpdateDto(TaskStatus.ON_HOLD);
        TaskResponseDTO responseDTO = new TaskResponseDTO(
                1L, "Задача 1", "1-ая задача", LocalDate.of(2026, 12, 20), updatedStatus.status(), false, LocalDateTime.of(2026, 12, 10, 10, 0), null);
        when(taskService.updateTaskStatus(taskId, updatedStatus.status())).thenReturn(responseDTO);

        mockMvc.perform(patch("/api/tasks/{id}/status", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedStatus)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("Задача 1"))
                .andExpect(jsonPath("$.description").value("1-ая задача"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-20"))
                .andExpect(jsonPath("$.status").value("ON_HOLD"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.completedAt").value(nullValue()));
        verify(taskService).updateTaskStatus(taskId, updatedStatus.status());
    }

    @Test
    void shouldThrowInvalidTaskStatusExceptionWhenUpdateTaskStatus() throws Exception {
        Long taskId = 1L;
        TaskStatusUpdateDto updatedStatus = new TaskStatusUpdateDto(TaskStatus.NEW);

        when(taskService.updateTaskStatus(taskId, updatedStatus.status()))
                .thenThrow(InvalidTaskStatusException.cannotTransition(TaskStatus.COMPLETED, TaskStatus.NEW));

        mockMvc.perform(patch("/api/tasks/{id}/status", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedStatus)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Нельзя перевести задачу из статуса COMPLETED в NEW"));
        verify(taskService).updateTaskStatus(taskId, updatedStatus.status());
    }

    @Test
    void shouldDeleteTaskById() throws Exception {
        Long taskId = 1L;
        mockMvc.perform(delete("/api/tasks/{id}", taskId))
                .andExpect(status().isNoContent());
        verify(taskService).deleteTask(taskId);
    }

    @Test
    void shouldThrowInvalidTaskStatusExceptionWhenDeleteTask() throws Exception {
        Long taskId = 1L;
        doThrow(InvalidTaskStatusException.cannotDelete(TaskStatus.COMPLETED)).when(taskService).deleteTask(taskId);
        mockMvc.perform(delete("/api/tasks/{id}", taskId))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Нельзя удалить задачу в статусе COMPLETED"));
        verify(taskService).deleteTask(taskId);
    }

    @Test
    void shouldThrowTaskNotFoundExceptionWhenDeleteTask() throws Exception {
        Long taskId = 99L;
        doThrow(new TaskNotFoundException("Задача с id: " + taskId + " не найдена")).when(taskService).deleteTask(taskId);
        mockMvc.perform(delete("/api/tasks/{id}", taskId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Задача с id: " + taskId + " не найдена"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
        verify(taskService).deleteTask(taskId);
    }

    @Test
    void shouldReturnForbiddenWhenAccessDenied() throws Exception {
        Long taskId = 10L;
        when(taskService.getTaskById(taskId)).thenThrow(new AccessDeniedException("Нет прав доступа к задаче с ID 10"));

        mockMvc.perform(get("/api/tasks/{id}", taskId))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Нет прав доступа к задаче с ID 10"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void shouldReturnTaskStatistics() throws Exception {
        TaskStatsResponseDTO stats = new TaskStatsResponseDTO(20, 7, 5, 2, 5, 1, 2);
        when(taskService.getTaskStatistics()).thenReturn(stats);

        mockMvc.perform(get("/api/tasks/stats"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.totalTasks").value(20))
                .andExpect(jsonPath("$.completedTasks").value(5))
                .andExpect(jsonPath("$.completedLast7Days").value(2));
    }
}