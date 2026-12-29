package ru.spbstu.smo;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

/**
 * Отображение результатов в консоли.
 * ОД3 (пошаговый режим): табличный календарь событий и текущее состояние модели.
 * ОР1 (автоматический режим): сводная таблица результатов.
 */
public class ConsoleView {
    private final PrintStream out;

    public ConsoleView(PrintStream out) {
        this.out = out;
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static String pct(double p) {
        return String.format(Locale.ROOT, "%.1f%%", p * 100);
    }

    /** Состояние до первого шага. */
    public void printInitial(SimulationEngine engine, SimulationConfig cfg) {
        out.println();
        out.println("=== Начальное состояние, t = 0.00 ===");
        out.println("Буфер: " + cfg.getBufferCapacity() + " мест; курьеров: " + cfg.getCourierCount()
                + "; время обслуживания ПЗ2: равномерно на [" + f(cfg.getMinServiceTime()) + "; "
                + f(cfg.getMaxServiceTime()) + "]");
        printCalendar(engine);
        printState(engine);
    }

    /** Один шаг: журнал шага, календарь, состояние. */
    public void printStep(SimulationEngine engine) {
        int step = engine.getStepCounter();
        out.println();
        out.println(String.format(Locale.ROOT, "=== Шаг %d, t = %s ===", step, f(engine.getCurrentTime())));
        printJournal(engine.getJournal().ofStep(step));
        printCalendar(engine);
        printState(engine);
    }

    public void printJournal(List<EventJournal.Entry> entries) {
        TextTable table = new TextTable("Шаг", "t", "Событие", "Описание");
        for (EventJournal.Entry e : entries) {
            table.addRow(String.valueOf(e.getStep()), f(e.getTime()), e.getKind().getTitle(), e.getText());
        }
        out.println("Журнал событий шага:");
        out.print(table.render());
    }

    /** Календарь событий: ближайшие запланированные события. */
    public void printCalendar(SimulationEngine engine) {
        TextTable table = new TextTable("№", "t", "Событие", "Участник");
        int n = 1;
        for (ScheduledEvent e : engine.getEventCalendar().snapshot()) {
            table.addRow(String.valueOf(n++), f(e.getTime()), e.getType().getTitle(), e.participant());
        }
        out.println("Календарь событий (запланировано):");
        if (n == 1) {
            out.println("  пусто");
        } else {
            out.print(table.render());
        }
    }

    public void printState(SimulationEngine engine) {
        StatisticsCollector st = engine.getStatistics();

        TextTable sources = new TextTable("Источник", "Приоритет", "Сгенерировано", "Отказов", "% отказа");
        for (Source s : engine.getSources()) {
            sources.addRow(s.getId() + " " + SimulationConfig.sourceName(s.getId()),
                    String.valueOf(s.getPriority()),
                    String.valueOf(st.getGeneratedCount(s.getId())),
                    String.valueOf(st.getRejectedCount(s.getId())),
                    pct(st.getRejectProbability(s.getId())));
        }
        sources.addRow("Всего", "", String.valueOf(st.getGeneratedCount(StatisticsCollector.TOTAL)),
                String.valueOf(st.getRejectedCount(StatisticsCollector.TOTAL)),
                pct(st.getRejectProbability(StatisticsCollector.TOTAL)));
        out.println("Источники:");
        out.print(sources.render());

        Buffer buffer = engine.getBuffer();
        List<Task> queue = buffer.snapshot();
        TextTable buf = new TextTable("Позиция", "Заявка", "Источник", "В буфере с");
        for (int i = 0; i < buffer.getCapacity(); i++) {
            if (i < queue.size()) {
                Task t = queue.get(i);
                buf.addRow(String.valueOf(i + 1), t.label(), String.valueOf(t.getSourceId()),
                        f(t.getBufferEnteredAt()));
            } else {
                buf.addRow(String.valueOf(i + 1), "-", "-", "-");
            }
        }
        out.println("Буфер (занято " + queue.size() + " из " + buffer.getCapacity() + "):");
        out.print(buf.render());

        TextTable couriers = new TextTable("Курьер", "Состояние", "Заявка", "Освободится в");
        for (Courier c : engine.getCouriers()) {
            if (c.isFree()) {
                couriers.addRow("К" + c.getId(), "свободен", "-", "-");
            } else {
                couriers.addRow("К" + c.getId(), "занят", c.getCurrentTask().label(), f(c.getBusyUntil()));
            }
        }
        out.println("Курьеры:");
        out.print(couriers.render());

        SelectionDispatcher sd = engine.getSelectionDispatcher();
        if (sd.getActiveBatchSourceId() == -1) {
            out.println("Активный пакет: нет (следующий формируется при первом выборе заявки)");
        } else {
            out.println("Активный пакет: источник " + sd.getActiveBatchSourceId()
                    + ", необработанных заявок пакета: " + sd.getActiveBatchPendingCount());
        }
        out.println("Указатели: нет (Д1ОЗ2 — очередь без указателя, Д2П1 — поиск курьера всегда с №1)");
    }

    /** ОР1: две таблицы результатов. */
    public void printSummary(SimulationEngine engine) {
        StatisticsCollector st = engine.getStatistics();
        out.println();
        out.println("=== Результаты моделирования (ОР1) ===");
        out.println("Время моделирования: " + f(st.getObservationTime()));
        out.println();
        out.println("Таблица 1. Характеристики источников");
        TextTable t1 = new TextTable("Источник", "Заявок", "Отказов", "p_отк", "T_преб", "T_БП", "T_обсл",
                "D_БП", "D_обсл");
        for (Source s : engine.getSources()) {
            t1.addRow(summaryRow(st, s.getId(), String.valueOf(s.getId())));
        }
        t1.addRow(summaryRow(st, StatisticsCollector.TOTAL, "Всего"));
        out.print(t1.render());
        out.println();
        out.println("Таблица 2. Характеристики приборов");
        TextTable t2 = new TextTable("Курьер", "Коэффициент использования");
        for (Courier c : engine.getCouriers()) {
            t2.addRow("К" + c.getId(), f(st.getCourierUtilization(c.getId())));
        }
        out.print(t2.render());
    }

    private static String[] summaryRow(StatisticsCollector st, int sourceId, String name) {
        return new String[] {
            name,
            String.valueOf(st.getGeneratedCount(sourceId)),
            String.valueOf(st.getRejectedCount(sourceId)),
            String.format(Locale.ROOT, "%.4f", st.getRejectProbability(sourceId)),
            f(st.getAverageSystemTime(sourceId)),
            f(st.getAverageWaitingTime(sourceId)),
            f(st.getAverageServiceTime(sourceId)),
            f(st.getWaitingTimeVariance(sourceId)),
            f(st.getServiceTimeVariance(sourceId))
        };
    }
}
