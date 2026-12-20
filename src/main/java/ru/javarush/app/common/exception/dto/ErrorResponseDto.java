package ru.javarush.app.common.exception.dto;

import java.time.LocalDateTime;

public record ErrorResponseDto(int status, String message, LocalDateTime timestamp) {
}
