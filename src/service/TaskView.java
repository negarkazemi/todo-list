package service;

import java.time.LocalDate;
import java.util.Optional;

import model.Priority;
import model.TaskStatus;

public record TaskView(long id, String title, Priority priority,
                       Optional<LocalDate> deadline, TaskStatus status) {
}
