package ru.spbstu.smo;

/** Источник сформировал новую заявку. */
public class TaskGeneratedEvent extends ScheduledEvent {
    private final Source source;

    public TaskGeneratedEvent(double time, Source source) {
        super(time);
        this.source = source;
    }

    public Source getSource() {
        return source;
    }

    @Override
    public EventType getType() {
        return EventType.TASK_GENERATED;
    }

    @Override
    public void execute(SimulationEngine engine) {
        engine.processTaskGenerated(this);
    }

    @Override
    public String participant() {
        return "Источник " + source.getId();
    }
}
