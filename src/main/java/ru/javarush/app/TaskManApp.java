package ru.javarush.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TaskManApp {
    public static void main(String[] args) {
        SpringApplication.run(TaskManApp.class, args);
    }
}