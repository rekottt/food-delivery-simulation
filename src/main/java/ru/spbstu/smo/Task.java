package ru.spbstu.smo;

/** Заявка (заказ на доставку). */
public class Task {
    private final int id;
    private final int sourceId;
    private final int priority;
    private final double createdAt;
    private double bufferEnteredAt = -1;
    private double serviceStartedAt = -1;
    private double completedAt = -1;
    private double rejectedAt = -1;
    private TaskStatus status = TaskStatus.CREATED;

    public Task(int id, int sourceId, int priority, double createdAt) {
        this.id = id;
        this.sourceId = sourceId;
        this.priority = priority;
        this.createdAt = createdAt;
    }

    public void markBuffered(double time) {
        status = TaskStatus.IN_BUFFER;
        bufferEnteredAt = time;
    }

    public void markProcessing(double time) {
        status = TaskStatus.PROCESSING;
        serviceStartedAt = time;
    }

    public void markCompleted(double time) {
        status = TaskStatus.COMPLETED;
        completedAt = time;
    }

    public void markRejected(double time) {
        status = TaskStatus.REJECTED;
        rejectedAt = time;
    }

    public int getId() {
        return id;
    }

    public int getSourceId() {
        return sourceId;
    }

    public int getPriority() {
        return priority;
    }

    public double getCreatedAt() {
        return createdAt;
    }

    public double getBufferEnteredAt() {
        return bufferEnteredAt;
    }

    public double getServiceStartedAt() {
        return serviceStartedAt;
    }

    public double getCompletedAt() {
        return completedAt;
    }

    public double getRejectedAt() {
        return rejectedAt;
    }

    public TaskStatus getStatus() {
        return status;
    }

    /** Время ожидания в буфере. */
    public double waitingTime() {
        return serviceStartedAt - bufferEnteredAt;
    }

    /** Время обслуживания (доставки). */
    public double serviceTime() {
        return completedAt - serviceStartedAt;
    }

    /** Время пребывания в системе. */
    public double systemTime() {
        return completedAt - createdAt;
    }

    /** Короткое имя вида «источник.номер», например 2.3. */
    public String label() {
        return sourceId + "." + id;
    }

    @Override
    public String toString() {
        return label();
    }
}
