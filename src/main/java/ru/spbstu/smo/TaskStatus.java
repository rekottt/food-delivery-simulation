package ru.spbstu.smo;

/** Состояния заявки на пути через систему. */
public enum TaskStatus {
    CREATED,
    IN_BUFFER,
    PROCESSING,
    COMPLETED,
    REJECTED
}
