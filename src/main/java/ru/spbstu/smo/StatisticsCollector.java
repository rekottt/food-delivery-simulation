package ru.spbstu.smo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Сбор статистики. Заявка попадает в статистику при генерации, при отказе
 * и при завершении обслуживания.
 */
public class StatisticsCollector {
    /** Идентификатор «все источники» для агрегированных значений. */
    public static final int TOTAL = -1;

    private static class SourceStats {
        int generated;
        int rejected;
        int started;
        int completed;
        double waitSum;
        double waitSqSum;
        double serviceSum;
        double serviceSqSum;
        double systemSum;
    }

    private final Map<Integer, SourceStats> bySource = new HashMap<>();
    private final Map<Integer, Double> courierBusyTime = new HashMap<>();
    private double observationTime = 0;

    public StatisticsCollector(List<Integer> sourceIds, List<Integer> courierIds) {
        for (int id : sourceIds) {
            bySource.put(id, new SourceStats());
        }
        for (int id : courierIds) {
            courierBusyTime.put(id, 0.0);
        }
    }

    public void recordGenerated(Task task) {
        bySource.get(task.getSourceId()).generated++;
    }

    public void recordRejected(Task task) {
        bySource.get(task.getSourceId()).rejected++;
    }

    public void recordServiceStart(Task task, Courier courier) {
        bySource.get(task.getSourceId()).started++;
    }

    public void recordCompleted(Task task, Courier courier) {
        SourceStats s = bySource.get(task.getSourceId());
        s.completed++;
        double wait = task.waitingTime();
        double service = task.serviceTime();
        s.waitSum += wait;
        s.waitSqSum += wait * wait;
        s.serviceSum += service;
        s.serviceSqSum += service * service;
        s.systemSum += task.systemTime();
        courierBusyTime.merge(courier.getId(), service, Double::sum);
    }

    public void setObservationTime(double time) {
        this.observationTime = time;
    }

    public double getObservationTime() {
        return observationTime;
    }

    private SourceStats aggregate(int sourceId) {
        if (sourceId != TOTAL) {
            return bySource.get(sourceId);
        }
        SourceStats sum = new SourceStats();
        for (SourceStats s : bySource.values()) {
            sum.generated += s.generated;
            sum.rejected += s.rejected;
            sum.started += s.started;
            sum.completed += s.completed;
            sum.waitSum += s.waitSum;
            sum.waitSqSum += s.waitSqSum;
            sum.serviceSum += s.serviceSum;
            sum.serviceSqSum += s.serviceSqSum;
            sum.systemSum += s.systemSum;
        }
        return sum;
    }

    public int getGeneratedCount(int sourceId) {
        return aggregate(sourceId).generated;
    }

    public int getRejectedCount(int sourceId) {
        return aggregate(sourceId).rejected;
    }

    public int getCompletedCount(int sourceId) {
        return aggregate(sourceId).completed;
    }

    /** p = m / n, где n — число сгенерированных заявок, m — число отказов. */
    public double getRejectProbability(int sourceId) {
        SourceStats s = aggregate(sourceId);
        return s.generated == 0 ? 0 : (double) s.rejected / s.generated;
    }

    /** Среднее время пребывания в системе (по обслуженным заявкам). */
    public double getAverageSystemTime(int sourceId) {
        SourceStats s = aggregate(sourceId);
        return s.completed == 0 ? 0 : s.systemSum / s.completed;
    }

    /** Среднее время ожидания в буфере. */
    public double getAverageWaitingTime(int sourceId) {
        SourceStats s = aggregate(sourceId);
        return s.completed == 0 ? 0 : s.waitSum / s.completed;
    }

    /** Среднее время обслуживания. */
    public double getAverageServiceTime(int sourceId) {
        SourceStats s = aggregate(sourceId);
        return s.completed == 0 ? 0 : s.serviceSum / s.completed;
    }

    public double getWaitingTimeVariance(int sourceId) {
        SourceStats s = aggregate(sourceId);
        if (s.completed == 0) {
            return 0;
        }
        double mean = s.waitSum / s.completed;
        return Math.max(0, s.waitSqSum / s.completed - mean * mean);
    }

    public double getServiceTimeVariance(int sourceId) {
        SourceStats s = aggregate(sourceId);
        if (s.completed == 0) {
            return 0;
        }
        double mean = s.serviceSum / s.completed;
        return Math.max(0, s.serviceSqSum / s.completed - mean * mean);
    }

    /** Суммарное время занятости курьера / общее время моделирования. */
    public double getCourierUtilization(int courierId) {
        if (observationTime <= 0) {
            return 0;
        }
        return courierBusyTime.getOrDefault(courierId, 0.0) / observationTime;
    }
}
