package ru.spbstu.smo;

/**
 * Типы календарных событий. Порядок констант важен: при одинаковом времени
 * освобождение курьера обрабатывается раньше генерации новой заявки.
 */
public enum EventType {
    COURIER_RELEASED("освобождение курьера"),
    TASK_GENERATED("генерация заявки");

    private final String title;

    EventType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
