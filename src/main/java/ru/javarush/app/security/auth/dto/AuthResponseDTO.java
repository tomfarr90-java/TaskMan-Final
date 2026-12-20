package ru.javarush.app.security.auth.dto;

public record AuthResponseDTO(String accessToken, String refreshToken) {}
