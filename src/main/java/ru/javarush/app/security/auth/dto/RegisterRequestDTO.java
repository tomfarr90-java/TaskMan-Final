package ru.javarush.app.security.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequestDTO(@NotBlank(message = "Имя не может быть пустым") String name,
                                 @NotBlank @Email(message = "Некорректный формат email") String email,
                                 @NotBlank(message = "Пароль не может быть пустым")
                                 @Size(min = 8, message = "Пароль должен быть минимум 2 символа") String password) {}
