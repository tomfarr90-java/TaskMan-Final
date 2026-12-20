package ru.javarush.app.task.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.javarush.app.task.entity.Task;
import ru.javarush.app.task.entity.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("SELECT t FROM Task t WHERE" +
            " (:userId IS NULL OR t.user.id = :userId)" +
            " AND (CAST(:status AS string) IS NULL OR t.status = :status)" +
            " AND (CAST(:dueDateFrom AS date) IS NULL OR t.dueDate >= :dueDateFrom)" +
            " AND (CAST(:dueDateTo AS date) IS NULL OR t.dueDate <= :dueDateTo)")
    Page<Task> findAllWithFilters(@Param("userId") Long userId,
                                  @Param("status") TaskStatus status,
                                  @Param("dueDateFrom") LocalDate dueDateFrom,
                                  @Param("dueDateTo") LocalDate dueDateTo,
                                  Pageable pageable);

    @Query("SELECT COUNT(t) FROM Task t WHERE" +
            " (:userId IS NULL OR t.user.id = :userId)" +
            " AND (CAST(:status AS string) IS NULL OR t.status = :status)" +
            " AND (CAST(:completedAfter AS timestamp) IS NULL OR t.completedAt >= :completedAfter)")
    long countTasks(@Param("userId") Long userId,
                    @Param("status") TaskStatus status,
                    @Param("completedAfter") LocalDateTime completedAfter);
}

