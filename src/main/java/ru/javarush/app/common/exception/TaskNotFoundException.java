package ru.javarush.app.common.exception;

public class TaskNotFoundException extends RuntimeException {

    public  TaskNotFoundException(Long id) {
        super("Задача с id: %d не найдена".formatted(id));
    }

    public TaskNotFoundException(String message) {
        super(message);
    }


}
