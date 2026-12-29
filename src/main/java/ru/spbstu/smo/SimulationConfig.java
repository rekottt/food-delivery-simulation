package ru.spbstu.smo;

/** Параметры модели. */
public class SimulationConfig {
    /** Названия источников; номер источника = индекс + 1 (он же приоритет). */
    public static final String[] SOURCE_NAMES = {
        "Премиум-подписка", "Мобильное приложение", "Веб-сайт"
    };

    private int bufferCapacity = 3;
    private int courierCount = 2;
    private double[] meanIntervals = {9.0, 7.0, 7.0};
    private double minServiceTime = 4.0;
    private double maxServiceTime = 8.0;
    private long seed = 42;
    /** Сколько заявок сгенерировать всего; 0 — без ограничения. */
    private int generationLimit = 0;

    public int getBufferCapacity() {
        return bufferCapacity;
    }

    public void setBufferCapacity(int bufferCapacity) {
        this.bufferCapacity = bufferCapacity;
    }

    public int getCourierCount() {
        return courierCount;
    }

    public void setCourierCount(int courierCount) {
        this.courierCount = courierCount;
    }

    public double[] getMeanIntervals() {
        return meanIntervals.clone();
    }

    public void setMeanIntervals(double[] meanIntervals) {
        this.meanIntervals = meanIntervals.clone();
    }

    public int getSourceCount() {
        return meanIntervals.length;
    }

    public double getMinServiceTime() {
        return minServiceTime;
    }

    public void setMinServiceTime(double minServiceTime) {
        this.minServiceTime = minServiceTime;
    }

    public double getMaxServiceTime() {
        return maxServiceTime;
    }

    public void setMaxServiceTime(double maxServiceTime) {
        this.maxServiceTime = maxServiceTime;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public int getGenerationLimit() {
        return generationLimit;
    }

    public void setGenerationLimit(int generationLimit) {
        this.generationLimit = generationLimit;
    }

    public static String sourceName(int sourceId) {
        return sourceId >= 1 && sourceId <= SOURCE_NAMES.length
                ? SOURCE_NAMES[sourceId - 1] : "Источник " + sourceId;
    }
}
