package ru.javarush.app.task.dto;

import ru.javarush.app.task.entity.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TaskResponseDTO(
        Long id,
        String title,
        String description,
        LocalDate dueDate,
        TaskStatus status,
        boolean overdue,
        LocalDateTime createdAt,
        LocalDateTime completedAt) {}
