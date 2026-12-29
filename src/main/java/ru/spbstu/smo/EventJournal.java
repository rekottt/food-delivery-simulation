package ru.spbstu.smo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Журнал событий для пошагового режима (ОД3). Служебный класс отображения:
 * на логику модели не влияет.
 */
public class EventJournal {
    /** Одна запись журнала. */
    public static class Entry {
        private final int step;
        private final double time;
        private final JournalKind kind;
        private final String text;

        Entry(int step, double time, JournalKind kind, String text) {
            this.step = step;
            this.time = time;
            this.kind = kind;
            this.text = text;
        }

        public int getStep() {
            return step;
        }

        public double getTime() {
            return time;
        }

        public JournalKind getKind() {
            return kind;
        }

        public String getText() {
            return text;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private int currentStep = 0;
    private double currentTime = 0;

    public void beginStep(int step, double time) {
        this.currentStep = step;
        this.currentTime = time;
    }

    public void add(JournalKind kind, String text) {
        entries.add(new Entry(currentStep, currentTime, kind, text));
    }

    public List<Entry> all() {
        return Collections.unmodifiableList(entries);
    }

    public List<Entry> ofStep(int step) {
        List<Entry> result = new ArrayList<>();
        for (Entry e : entries) {
            if (e.getStep() == step) {
                result.add(e);
            }
        }
        return result;
    }
}
