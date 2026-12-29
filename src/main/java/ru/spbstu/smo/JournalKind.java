package ru.spbstu.smo;

/** Виды записей журнала шага (события для отображения в пошаговом режиме). */
public enum JournalKind {
    GENERATED("заявка сгенерирована"),
    TO_BUFFER("заявка отправлена в буфер"),
    REJECTED("отказ новой заявке (Д1ОО5)"),
    BATCH_FORMED("сформирован пакет (Д2Б5)"),
    SELECTED("выбор заявки из пакета"),
    TO_COURIER("отправка на обработку (Д2П1)"),
    IDLE("курьер простаивает"),
    COMPLETED("обработка завершена"),
    BATCH_CLOSED("пакет обработан"),
    SOURCE_STOPPED("источники остановлены");

    private final String title;

    JournalKind(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
