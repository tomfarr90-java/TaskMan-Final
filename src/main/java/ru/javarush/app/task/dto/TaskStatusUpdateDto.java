package ru.javarush.app.task.dto;

import jakarta.validation.constraints.NotNull;
import ru.javarush.app.task.entity.TaskStatus;

public record TaskStatusUpdateDto(@NotNull(message = "Статус не может быть null") TaskStatus status) {}
