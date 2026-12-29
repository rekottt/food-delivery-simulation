package ru.spbstu.smo;

/** Календарное событие: переводит модельное время вперёд. */
public abstract class ScheduledEvent {
    private final double time;
    private long sequenceNumber;

    protected ScheduledEvent(double time) {
        this.time = time;
    }

    public double getTime() {
        return time;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    /** Вызывается только календарём при добавлении события. */
    void assignSequenceNumber(long number) {
        this.sequenceNumber = number;
    }

    public abstract EventType getType();

    public abstract void execute(SimulationEngine engine);

    /** Кто участвует в событии (для таблицы календаря). */
    public abstract String participant();
}
