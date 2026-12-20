package ru.javarush.app.task.dto;

public record TaskStatsResponseDTO(
        long totalTasks,
        long newTasks,
        long inProgressTasks,
        long onHoldTasks,
        long completedTasks,
        long cancelledTasks,
        long completedLast7Days
) {
}
