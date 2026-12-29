package ru.spbstu.smo;

/** Курьер завершил обслуживание заявки. */
public class CourierReleasedEvent extends ScheduledEvent {
    private final Courier courier;
    private final Task task;

    public CourierReleasedEvent(double time, Courier courier, Task task) {
        super(time);
        this.courier = courier;
        this.task = task;
    }

    public Courier getCourier() {
        return courier;
    }

    public Task getTask() {
        return task;
    }

    @Override
    public EventType getType() {
        return EventType.COURIER_RELEASED;
    }

    @Override
    public void execute(SimulationEngine engine) {
        engine.processCourierReleased(this);
    }

    @Override
    public String participant() {
        return "К" + courier.getId() + " (заявка " + task.label() + ")";
    }
}
