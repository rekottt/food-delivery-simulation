package ru.spbstu.smo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Движок моделирования: берёт ближайшее событие из календаря и выполняет его. */
public class SimulationEngine {
    private double currentTime = 0;
    private int stepCounter = 0;
    private int generatedTotal = 0;
    private final int generationLimit;
    private final List<Source> sources = new ArrayList<>();
    private final List<Courier> couriers = new ArrayList<>();
    private final Buffer buffer;
    private final EventCalendar eventCalendar = new EventCalendar();
    private final EventJournal journal = new EventJournal();
    private final StatisticsCollector statistics;
    private final PlacementDispatcher placementDispatcher;
    private final SelectionDispatcher selectionDispatcher;

    public SimulationEngine(SimulationConfig config) {
        this.generationLimit = config.getGenerationLimit();
        double[] means = config.getMeanIntervals();
        List<Integer> sourceIds = new ArrayList<>();
        for (int i = 0; i < means.length; i++) {
            int id = i + 1;
            sources.add(new Source(id, id, means[i], config.getSeed() * 31 + id));
            sourceIds.add(id);
        }
        List<Integer> courierIds = new ArrayList<>();
        for (int i = 1; i <= config.getCourierCount(); i++) {
            couriers.add(new Courier(i, config.getMinServiceTime(), config.getMaxServiceTime(),
                    config.getSeed() * 31 + 100 + i));
            courierIds.add(i);
        }
        buffer = new Buffer(config.getBufferCapacity());
        statistics = new StatisticsCollector(sourceIds, courierIds);
        selectionDispatcher = new SelectionDispatcher(buffer, couriers, eventCalendar, statistics, journal);
        placementDispatcher = new PlacementDispatcher(buffer, selectionDispatcher, statistics, journal);
    }

    /** Планирует первую генерацию каждого источника. */
    public void initialize() {
        for (Source s : sources) {
            eventCalendar.add(new TaskGeneratedEvent(s.getNextGenerationTime(0), s));
        }
    }

    /** Один шаг: от текущего особого события до ближайшего следующего. */
    public boolean step() {
        if (eventCalendar.isEmpty()) {
            return false;
        }
        ScheduledEvent event = eventCalendar.next();
        currentTime = event.getTime();
        stepCounter++;
        journal.beginStep(stepCounter, currentTime);
        event.execute(this);
        statistics.setObservationTime(currentTime);
        return true;
    }

    /** Выполняет события, пока они есть в календаре. */
    public void runToCompletion() {
        while (step()) {
            // шаги выполняются в step()
        }
    }

    void processTaskGenerated(TaskGeneratedEvent event) {
        Source source = event.getSource();
        Task task = source.generateTask(currentTime);
        generatedTotal++;
        journal.add(JournalKind.GENERATED, String.format(Locale.ROOT,
                "источник %d (%s) сгенерировал заявку %s", source.getId(),
                SimulationConfig.sourceName(source.getId()), task.label()));
        if (generationLimit > 0 && generatedTotal >= generationLimit) {
            eventCalendar.removeAll(EventType.TASK_GENERATED);
            journal.add(JournalKind.SOURCE_STOPPED, String.format(Locale.ROOT,
                    "сгенерировано заявок: %d — источники остановлены, система дорабатывает остаток",
                    generatedTotal));
        } else {
            eventCalendar.add(new TaskGeneratedEvent(source.getNextGenerationTime(currentTime), source));
        }
        placementDispatcher.placeTask(task, currentTime);
    }

    void processCourierReleased(CourierReleasedEvent event) {
        Courier courier = event.getCourier();
        Task task = courier.finishProcessing(currentTime);
        task.markCompleted(currentTime);
        statistics.recordCompleted(task, courier);
        journal.add(JournalKind.COMPLETED, String.format(Locale.ROOT,
                "К%d завершил обслуживание заявки %s (ожидание %.2f, обслуживание %.2f)",
                courier.getId(), task.label(), task.waitingTime(), task.serviceTime()));
        selectionDispatcher.onCourierReleased(currentTime);
    }

    public double getCurrentTime() {
        return currentTime;
    }

    public int getStepCounter() {
        return stepCounter;
    }

    public List<Source> getSources() {
        return sources;
    }

    public List<Courier> getCouriers() {
        return couriers;
    }

    public Buffer getBuffer() {
        return buffer;
    }

    public EventCalendar getEventCalendar() {
        return eventCalendar;
    }

    public EventJournal getJournal() {
        return journal;
    }

    public StatisticsCollector getStatistics() {
        return statistics;
    }

    public SelectionDispatcher getSelectionDispatcher() {
        return selectionDispatcher;
    }
}
