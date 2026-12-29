package ru.spbstu.smo;

import java.util.Random;

/**
 * Источник заявок (канал оформления заказа). ИБ — источник бесконечный,
 * ИЗ1 — пуассоновский поток: интервалы между заявками распределены
 * экспоненциально со средним meanInterval.
 */
public class Source {
    private final int id;
    private final int priority;
    private final double meanInterval;
    private int generatedCount = 0;
    private final Random random;

    public Source(int id, int priority, double meanInterval, long seed) {
        this.id = id;
        this.priority = priority;
        this.meanInterval = meanInterval;
        this.random = new Random(seed);
    }

    public Task generateTask(double time) {
        generatedCount++;
        return new Task(generatedCount, id, priority, time);
    }

    /** Момент следующей генерации по экспоненциальному закону (ИЗ1). */
    public double getNextGenerationTime(double time) {
        double u = random.nextDouble();
        return time - meanInterval * Math.log(1.0 - u);
    }

    public int getId() {
        return id;
    }

    public int getPriority() {
        return priority;
    }

    public double getMeanInterval() {
        return meanInterval;
    }

    public int getGeneratedCount() {
        return generatedCount;
    }
}
