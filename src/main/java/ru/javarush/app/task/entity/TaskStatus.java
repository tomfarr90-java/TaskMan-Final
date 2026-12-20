package ru.javarush.app.task.entity;

public enum TaskStatus {
    NEW,
    IN_PROGRESS,
    ON_HOLD,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(TaskStatus newStatus) {
        return switch (this) {
            case NEW ->
                    newStatus == IN_PROGRESS || newStatus == COMPLETED || newStatus == ON_HOLD || newStatus == CANCELLED;
            case IN_PROGRESS -> newStatus == ON_HOLD || newStatus == COMPLETED || newStatus == CANCELLED;
            case ON_HOLD -> newStatus == IN_PROGRESS || newStatus == COMPLETED || newStatus == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED;
    }

    public boolean isEditable() {
        return !isFinal();
    }

    public boolean isDeletable() {
        return this == NEW || this == CANCELLED;
    }

}
