package ru.javarush.app.common.exception;

public class UserAlreadyExistException extends RuntimeException {

    public UserAlreadyExistException(String email) {
        super("Пользователь с email %s уже существует".formatted(email));
    }

}
