package ru.javarush.app.task.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;


public record TaskRequestDTO(
        @NotBlank(message = "Название задачи не может быть пустым")
        @Size(max = 100, message = "Название не должно превышать 100 символов")
        String title,
        @Size(max = 255, message = "Описание не должно превышать 255 символов")
        String description,
        @FutureOrPresent(message = "Дедлайн не может быть в прошлом")
        @NotNull(message = "Дедлайн обязателен для заполнения")
        LocalDate dueDate
) {
    public TaskRequestDTO {
        if (title != null) {
            title = title.trim();
        }

        if (description != null) {
            description = description.trim();
        }
    }
}
