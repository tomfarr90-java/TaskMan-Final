package ru.javarush.app.common.exception;

import ru.javarush.app.task.entity.TaskStatus;

public class InvalidTaskStatusException extends RuntimeException {

    public InvalidTaskStatusException(String message) {
        super(message);
    }

    public static InvalidTaskStatusException cannotEdit(TaskStatus currentStatus) {
        return new InvalidTaskStatusException("Нельзя редактировать задачу в статусе %s".formatted(currentStatus));
    }

    public static InvalidTaskStatusException cannotDelete(TaskStatus currentStatus) {
        return new InvalidTaskStatusException("Нельзя удалить задачу в статусе %s".formatted(currentStatus));
    }

    public static InvalidTaskStatusException cannotTransition(TaskStatus currentStatus, TaskStatus newStatus) {
        return new InvalidTaskStatusException("Нельзя перевести задачу из статуса %s в %s".formatted(currentStatus, newStatus));
    }


}
