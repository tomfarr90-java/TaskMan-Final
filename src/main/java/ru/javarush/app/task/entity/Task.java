package ru.javarush.app.task.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import ru.javarush.app.common.exception.InvalidTaskStatusException;
import ru.javarush.app.user.entity.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tasks")
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String title;
    private String description;
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status = TaskStatus.NEW;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public Task() {
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public void validateEditable() {
        if (!this.status.isEditable()) {
            throw InvalidTaskStatusException.cannotEdit(this.status);
        }
    }

    public void changeStatus(TaskStatus newStatus) {
        if (!this.status.canTransitionTo(newStatus)) {
            throw InvalidTaskStatusException.cannotTransition(this.status, newStatus);
        }

        if (newStatus == TaskStatus.COMPLETED) {
            this.completedAt = LocalDateTime.now();
        }

        this.status = newStatus;
    }

    public boolean isOverdue() {
        return !this.status.isFinal() && this.dueDate != null && this.dueDate.isBefore(LocalDate.now());
    }

    public void validateDeletable() {
        if (!this.status.isDeletable()) {
            throw InvalidTaskStatusException.cannotDelete(this.status);
        }
    }
}
