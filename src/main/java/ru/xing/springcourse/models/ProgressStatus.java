package ru.xing.springcourse.models;

public enum ProgressStatus {
    NOT_STARTED,    // Не начато
    IN_PROGRESS,    // В процессе
    COMPLETED,      // Завершено (ожидает проверки)
    APPROVED,       // Одобрено учителем (зеленый +)
    REJECTED        // Отклонено учителем (красный -)
}
