package ru.javarush.app.task.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import ru.javarush.app.common.exception.TaskNotFoundException;
import ru.javarush.app.security.user.CurrentUserProvider;
import ru.javarush.app.task.mapper.TaskMapper;
import ru.javarush.app.task.repository.TaskRepository;
import ru.javarush.app.task.dto.TaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;
import ru.javarush.app.task.dto.TaskStatsResponseDTO;
import ru.javarush.app.task.entity.Task;
import ru.javarush.app.task.entity.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;


@Service
public class TaskService {
    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;
    private final CurrentUserProvider currentUserProvider;

    public TaskService(TaskRepository taskRepository, TaskMapper taskMapper, CurrentUserProvider currentUserProvider) {
        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional(readOnly = true)
    public Page<TaskResponseDTO> getAllTasks(TaskStatus status,
                                             LocalDate dueDateFrom,
                                             LocalDate dueDateTo,
                                             Pageable pageable) {
        Long targetUserId = currentUserProvider.isAdmin() ? null : currentUserProvider.getCurrentUserId();
        Page<Task> tasks = taskRepository.findAllWithFilters(targetUserId,status,dueDateFrom,dueDateTo,pageable);
        return tasks.map(taskMapper::toResponseDto);
    }

    @Transactional
    public TaskResponseDTO addTask(TaskRequestDTO taskRequest) {
        Task task = taskMapper.toEntity(taskRequest);
        task.setUser(currentUserProvider.getCurrentUser());
        Task savedTask = taskRepository.save(task);
        return taskMapper.toResponseDto(savedTask);
    }

    @Transactional
    public TaskResponseDTO updateTask(Long id, TaskRequestDTO taskRequest) {
        Task existingTask = findTaskOrElseThrow(id);
        checkAccess(existingTask);
        existingTask.validateEditable();
        taskMapper.updateEntityFromDto(taskRequest, existingTask);
        return taskMapper.toResponseDto(existingTask);
    }

    @Transactional
    public TaskResponseDTO updateTaskStatus(Long id, TaskStatus newStatus) {
        Task existingTask = findTaskOrElseThrow(id);
        checkAccess(existingTask);
        existingTask.changeStatus(newStatus);
        return taskMapper.toResponseDto(existingTask);
    }

    @Transactional
    public void deleteTask(Long id) {
        Task existingTask = findTaskOrElseThrow(id);
        checkAccess(existingTask);
        existingTask.validateDeletable();
        taskRepository.delete(existingTask);
    }

    @Transactional(readOnly = true)
    public TaskResponseDTO getTaskById(Long id) {
        Task existingTask = findTaskOrElseThrow(id);
        checkAccess(existingTask);
        return taskMapper.toResponseDto(existingTask);
    }

    private Task findTaskOrElseThrow(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }

    private void checkAccess(Task task) {
        if (!currentUserProvider.isAdmin()
                && !task.getUser().getId().equals(currentUserProvider.getCurrentUserId())) {
            throw new AccessDeniedException("Нет прав доступа к задаче с ID " + task.getId());
        }
    }

    @Transactional(readOnly = true)
    public TaskStatsResponseDTO getTaskStatistics() {
        Long userId = currentUserProvider.isAdmin() ? null : currentUserProvider.getCurrentUserId();

        return new TaskStatsResponseDTO(
                taskRepository.countTasks(userId, null, null),
                taskRepository.countTasks(userId, TaskStatus.NEW, null),
                taskRepository.countTasks(userId, TaskStatus.IN_PROGRESS, null),
                taskRepository.countTasks(userId, TaskStatus.ON_HOLD, null),
                taskRepository.countTasks(userId, TaskStatus.COMPLETED, null),
                taskRepository.countTasks(userId, TaskStatus.CANCELLED, null),
                taskRepository.countTasks(userId, TaskStatus.COMPLETED, LocalDateTime.now().minusDays(7))
        );
    }
}
