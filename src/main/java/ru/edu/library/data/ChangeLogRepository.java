package ru.edu.library.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChangeLogRepository extends JpaRepository<ChangeLogEntry, Long> {
    boolean existsByEventId(String eventId);
    List<ChangeLogEntry> findAllByOrderByIdDesc();
}
