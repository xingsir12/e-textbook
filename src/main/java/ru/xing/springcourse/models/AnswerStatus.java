package ru.xing.springcourse.models;

public enum AnswerStatus {
    PENDING,        // Ожидает проверки
    UNDER_REVIEW,   // На проверке
    ACCEPTED,       // Принято
    REJECTED,       // Отклонено
    NEEDS_REVISION  // Требуется доработка
}
