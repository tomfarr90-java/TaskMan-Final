package ru.javarush.app.security.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AuthRequestDTO(@NotBlank @Email(message = "Некорректный формат email") String email,
                             @NotBlank String password) {
}
