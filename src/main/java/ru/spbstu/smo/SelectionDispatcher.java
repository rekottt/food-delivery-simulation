package ru.spbstu.smo;

import java.util.List;
import java.util.Locale;

/**
 * Диспетчер выбора. Запускается по двум триггерам: заявка добавлена в буфер
 * или курьер освободился.
 *
 * Д2Б5 — заявки выбираются пакетами. Пакет формируется, когда свободный курьер
 * впервые выбирает заявку: берётся источник с наивысшим приоритетом среди
 * заявок буфера, пакет фиксируется составом его заявок и не расширяется.
 * Пока пакет не обработан полностью, курьеры берут только его заявки.
 *
 * Д2П1 — свободный курьер ищется с курьера №1 по возрастанию номера.
 */
public class SelectionDispatcher {
    private final Buffer buffer;
    private final List<Courier> couriers;
    private int activeBatchSourceId = -1;
    private int activeBatchPendingCount = 0;
    private final EventCalendar eventCalendar;
    private final StatisticsCollector statistics;
    private final EventJournal journal;

    public SelectionDispatcher(Buffer buffer, List<Courier> couriers, EventCalendar eventCalendar,
                               StatisticsCollector statistics, EventJournal journal) {
        this.buffer = buffer;
        this.couriers = couriers;
        this.eventCalendar = eventCalendar;
        this.statistics = statistics;
        this.journal = journal;
    }

    /** Триггер 1: в буфер добавлена заявка. */
    public void onTaskAdded(double time) {
        tryDispatch(time);
    }

    /** Триггер 2: курьер освободился (завершённая заявка принадлежала активному пакету). */
    public void onCourierReleased(double time) {
        if (activeBatchSourceId != -1) {
            activeBatchPendingCount--;
            if (activeBatchPendingCount == 0) {
                journal.add(JournalKind.BATCH_CLOSED, String.format(Locale.ROOT,
                        "пакет источника %d полностью обработан", activeBatchSourceId));
                activeBatchSourceId = -1;
            }
        }
        tryDispatch(time);
    }

    private void tryDispatch(double time) {
        while (!buffer.isEmpty()) {
            Courier courier = findFreeCourierByPriority();
            if (courier == null) {
                return;
            }
            if (activeBatchSourceId == -1) {
                formBatch();
            }
            int waitingInBatch = activeBatchPendingCount - busyCouriers();
            if (waitingInBatch <= 0) {
                journal.add(JournalKind.IDLE, String.format(Locale.ROOT,
                        "К%d свободен, но заявок пакета источника %d в буфере нет — "
                                + "заявки других источников брать нельзя, пока пакет не обработан",
                        courier.getId(), activeBatchSourceId));
                return;
            }
            Task task = buffer.tasksOfSource(activeBatchSourceId).get(0);
            journal.add(JournalKind.SELECTED, String.format(Locale.ROOT,
                    "из пакета источника %d выбрана заявка %s (первая по порядку поступления)",
                    activeBatchSourceId, task.label()));
            buffer.removeTask(task);
            double duration = courier.startProcessing(task, time);
            task.markProcessing(time);
            statistics.recordServiceStart(task, courier);
            eventCalendar.add(new CourierReleasedEvent(time + duration, courier, task));
            journal.add(JournalKind.TO_COURIER, String.format(Locale.ROOT,
                    "заявка %s передана курьеру К%d (свободный курьер с наименьшим номером), "
                            + "обслуживание %.2f, до t=%.2f",
                    task.label(), courier.getId(), duration, time + duration));
        }
    }

    /** Фиксирует пакет: источник с наивысшим приоритетом и все его заявки в буфере. */
    private void formBatch() {
        activeBatchSourceId = buffer.mostPrioritySourceId();
        activeBatchPendingCount = buffer.tasksOfSource(activeBatchSourceId).size();
        journal.add(JournalKind.BATCH_FORMED, String.format(Locale.ROOT,
                "наивысший приоритет у источника %d, в пакет вошло заявок: %d (пакет не расширяется)",
                activeBatchSourceId, activeBatchPendingCount));
    }

    /** Д2П1: поиск с курьера №1 по возрастанию номера. */
    private Courier findFreeCourierByPriority() {
        for (Courier c : couriers) {
            if (c.isFree()) {
                return c;
            }
        }
        return null;
    }

    private int busyCouriers() {
        int n = 0;
        for (Courier c : couriers) {
            if (!c.isFree()) {
                n++;
            }
        }
        return n;
    }

    public int getActiveBatchSourceId() {
        return activeBatchSourceId;
    }

    public int getActiveBatchPendingCount() {
        return activeBatchPendingCount;
    }
}
