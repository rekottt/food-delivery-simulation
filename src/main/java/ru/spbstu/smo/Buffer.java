package ru.spbstu.smo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Общая ограниченная очередь.
 * Д1ОЗ2: новая заявка встаёт в конец очереди; при изъятии заявки остальные
 * сдвигаются к началу, пропусков нет.
 */
public class Buffer {
    private final int capacity;
    private final List<Task> queue = new ArrayList<>();

    public Buffer(int capacity) {
        this.capacity = capacity;
    }

    public boolean isFull() {
        return queue.size() >= capacity;
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public int size() {
        return queue.size();
    }

    public int getCapacity() {
        return capacity;
    }

    /** Ставит заявку в конец очереди */
    public boolean enqueue(Task task) {
        if (isFull()) {
            return false;
        }
        queue.add(task);
        return true;
    }

    /** Изымает заявку; заявки, стоявшие за ней, сдвигаются к началу (Д1ОЗ2). */
    public void removeTask(Task task) {
        queue.remove(task);
    }

    /** Заявки указанного источника в порядке поступления. */
    public List<Task> tasksOfSource(int sourceId) {
        List<Task> result = new ArrayList<>();
        for (Task t : queue) {
            if (t.getSourceId() == sourceId) {
                result.add(t);
            }
        }
        return result;
    }

    /** Источник с наивысшим приоритетом (наименьший номер) среди заявок буфера; -1, если буфер пуст. */
    public int mostPrioritySourceId() {
        int bestSource = -1;
        int bestPriority = Integer.MAX_VALUE;
        for (Task t : queue) {
            if (t.getPriority() < bestPriority) {
                bestPriority = t.getPriority();
                bestSource = t.getSourceId();
            }
        }
        return bestSource;
    }

    /** Копия очереди для отображения. */
    public List<Task> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(queue));
    }
}
