package ru.spbstu.smo;

import java.util.Random;

/**
 * Курьер (прибор). Обслуживает одну заявку за раз; ПЗ2 — время обслуживания
 * распределено равномерно на отрезке [minServiceTime; maxServiceTime].
 */
public class Courier {
    private final int id;
    private Task currentTask;
    private boolean busy;
    private double busyFrom;
    private double busyUntil;
    private double totalBusyTime;
    private final double minServiceTime;
    private final double maxServiceTime;
    private final Random random;

    public Courier(int id, double minServiceTime, double maxServiceTime, long seed) {
        this.id = id;
        this.minServiceTime = minServiceTime;
        this.maxServiceTime = maxServiceTime;
        this.random = new Random(seed);
    }

    public boolean isFree() {
        return !busy;
    }

    /** Начинает обслуживание и возвращает длительность (ПЗ2). */
    public double startProcessing(Task task, double time) {
        if (busy) {
            throw new IllegalStateException("Курьер " + id + " уже занят");
        }
        double duration = generateServiceDuration();
        currentTask = task;
        busy = true;
        busyFrom = time;
        busyUntil = time + duration;
        return duration;
    }

    /** Завершает обслуживание и возвращает обслуженную заявку. */
    public Task finishProcessing(double time) {
        Task done = currentTask;
        totalBusyTime += time - busyFrom;
        currentTask = null;
        busy = false;
        return done;
    }

    private double generateServiceDuration() {
        return minServiceTime + (maxServiceTime - minServiceTime) * random.nextDouble();
    }

    public int getId() {
        return id;
    }

    public Task getCurrentTask() {
        return currentTask;
    }

    public double getBusyUntil() {
        return busyUntil;
    }

    public double getTotalBusyTime() {
        return totalBusyTime;
    }
}
