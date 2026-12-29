package ru.spbstu.smo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Календарь событий. Порядок: по возрастанию времени; при равном времени
 * освобождение курьера раньше генерации; затем по порядковому номеру.
 */
public class EventCalendar {
    private static final Comparator<ScheduledEvent> ORDER = (a, b) -> {
        int byTime = Double.compare(a.getTime(), b.getTime());
        if (byTime != 0) {
            return byTime;
        }
        int byType = Integer.compare(a.getType().ordinal(), b.getType().ordinal());
        if (byType != 0) {
            return byType;
        }
        return Long.compare(a.getSequenceNumber(), b.getSequenceNumber());
    };

    private final PriorityQueue<ScheduledEvent> events = new PriorityQueue<>(ORDER);
    private long nextSequenceNumber = 0;

    public void add(ScheduledEvent event) {
        event.assignSequenceNumber(nextSequenceNumber++);
        events.add(event);
    }

    public ScheduledEvent next() {
        return events.poll();
    }

    public boolean isEmpty() {
        return events.isEmpty();
    }

    /** Убирает все события указанного типа (источники останавливаются). */
    public void removeAll(EventType type) {
        events.removeIf(e -> e.getType() == type);
    }

    /** Запланированные события в порядке обработки (для таблицы). */
    public List<ScheduledEvent> snapshot() {
        List<ScheduledEvent> list = new ArrayList<>(events);
        list.sort(ORDER);
        return list;
    }
}
