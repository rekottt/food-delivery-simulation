package ru.spbstu.smo;

import java.util.Locale;

/**
 * Диспетчер постановки. Работает только с буфером и ничего не знает о
 * курьерах. Д1ОЗ2 — постановка в конец очереди; Д1ОО5 — при переполнении
 * отказ получает вновь пришедшая заявка, буфер не меняется.
 */
public class PlacementDispatcher {
    private final Buffer buffer;
    private final SelectionDispatcher selectionDispatcher;
    private final StatisticsCollector statistics;
    private final EventJournal journal;

    public PlacementDispatcher(Buffer buffer, SelectionDispatcher selectionDispatcher,
                               StatisticsCollector statistics, EventJournal journal) {
        this.buffer = buffer;
        this.selectionDispatcher = selectionDispatcher;
        this.statistics = statistics;
        this.journal = journal;
    }

    public void placeTask(Task task, double time) {
        statistics.recordGenerated(task);
        if (buffer.isFull()) {
            task.markRejected(time);
            statistics.recordRejected(task);
            journal.add(JournalKind.REJECTED, String.format(Locale.ROOT,
                    "заявка %s: буфер заполнен (%d/%d), отказ получает новая заявка, буфер не меняется",
                    task.label(), buffer.size(), buffer.getCapacity()));
            return;
        }
        buffer.enqueue(task);
        task.markBuffered(time);
        journal.add(JournalKind.TO_BUFFER, String.format(Locale.ROOT,
                "заявка %s поставлена в конец очереди, позиция %d из %d (Д1ОЗ2)",
                task.label(), buffer.size(), buffer.getCapacity()));
        selectionDispatcher.onTaskAdded(time);
    }
}
