package ru.spbstu.smo;

import java.util.*;

/**
 * Самопроверка модели: прогоняет сотни случайных конфигураций и после каждого шага проверяет
 * инварианты Д1ОЗ2, Д1ОО5, Д2П1, Д2Б5 и баланс статистики. Запуск: ModelCheck.main().
 */
public class ModelCheck {
    static class RecCourier extends Courier {
        final List<Courier> all;
        final List<int[]> log = new ArrayList<>(); // {chosenId, busyMaskOfLowerIds}
        RecCourier(int id, double mn, double mx, long seed, List<Courier> all) { super(id, mn, mx, seed); this.all = all; }
        @Override public double startProcessing(Task t, double time) {
            // все курьеры с меньшим номером должны быть заняты (Д2П1)
            for (Courier c : all) {
                if (c.getId() < getId() && c.isFree()) throw new AssertionError("Д2П1 нарушено: свободен К" + c.getId() + ", выбран К" + getId());
            }
            return super.startProcessing(t, time);
        }
    }

    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    static int idleSeen = 0, lateSameSourceSeen = 0, batchesFormed = 0, rejectsSeen = 0, multiBatch = 0;

    static void run(long seed, int buf, int cour, double[] means, double tmin, double tmax, int limit) {
        SimulationConfig cfg = new SimulationConfig();
        cfg.setBufferCapacity(buf); cfg.setCourierCount(cour); cfg.setMeanIntervals(means);
        cfg.setMinServiceTime(tmin); cfg.setMaxServiceTime(tmax); cfg.setSeed(seed); cfg.setGenerationLimit(limit);
        SimulationEngine e = new SimulationEngine(cfg);
        List<Courier> cs = e.getCouriers();
        for (int i = 0; i < cs.size(); i++) cs.set(i, new RecCourier(i + 1, tmin, tmax, seed * 31 + 100 + i + 1, cs));
        e.initialize();

        SelectionDispatcher sd = e.getSelectionDispatcher();
        Set<Task> members = new HashSet<>();
        int activeSrc = -1;
        double lastTime = -1;
        Set<Task> alreadyProcessing = new HashSet<>();
        Map<Integer,Integer> lastStartedId = new HashMap<>();
        int batchesThisRun = 0;
        Set<Task> seenTasks = new HashSet<>();

        while (true) {
            // состояние до шага
            Set<Task> bufBefore = new HashSet<>(e.getBuffer().snapshot());
            if (!e.step()) break;
            check(e.getCurrentTime() >= lastTime, "время идёт назад");
            lastTime = e.getCurrentTime();
            Buffer b = e.getBuffer();
            check(b.size() <= b.getCapacity(), "переполнение буфера");
            // курьеры
            Set<Task> inService = new HashSet<>();
            for (Courier c : cs) {
                if (c.isFree()) check(c.getCurrentTask() == null, "свободный курьер держит заявку");
                else { check(c.getCurrentTask().getStatus() == TaskStatus.PROCESSING, "статус"); inService.add(c.getCurrentTask()); }
            }
            // новые запущенные в этом шаге
            Set<Task> newlyStarted = new HashSet<>();
            for (Task t : inService) if (!alreadyProcessing.contains(t)) newlyStarted.add(t);
            // новая активная партия?
            int src = sd.getActiveBatchSourceId();
            boolean closedNow = false, formedNow = false;
            for (EventJournal.Entry en : e.getJournal().ofStep(e.getStepCounter())) {
                if (en.getKind() == JournalKind.BATCH_CLOSED) closedNow = true;
                if (en.getKind() == JournalKind.BATCH_FORMED) formedNow = true;
            }
            if (closedNow) {
                for (Task t : members) check(t.getStatus() == TaskStatus.COMPLETED, "пакет закрыт, а заявка не завершена: " + t);
                members.clear();
            }
            check(!formedNow || src != -1, "пакет сформирован, но src=-1 (закрыт в том же шаге?)");
            if (formedNow) {
                batchesFormed++; batchesThisRun++;
                // члены = заявки источника src в буфере + запущенные в этом шаге
                members.clear();
                members.addAll(b.tasksOfSource(src));
                for (Task t : newlyStarted) { check(t.getSourceId() == src, "в новой партии заявка чужого источника"); members.add(t); }
                // приоритет: у src минимальный номер среди буфера+запущенных сейчас
                int minSrc = Integer.MAX_VALUE;
                for (Task t : b.snapshot()) minSrc = Math.min(minSrc, t.getSourceId());
                for (Task t : newlyStarted) minSrc = Math.min(minSrc, t.getSourceId());
                check(minSrc == src, "пакет сформирован не по наивысшему приоритету: " + src + " vs " + minSrc);
                check(sd.getActiveBatchPendingCount() == members.size(), "pending != размер пакета при формировании");
            } else if (src != -1) {
                for (Task t : newlyStarted) check(members.contains(t), "запущена заявка не из пакета (расширение пакета): " + t);
            }
            // FIFO по источнику
            List<Task> orderedStarted = new ArrayList<>(newlyStarted);
            orderedStarted.sort(Comparator.comparingInt((Task x) -> x.getSourceId()).thenComparingInt(x -> x.getId()));
            for (Task t : orderedStarted) {
                int prev = lastStartedId.getOrDefault(t.getSourceId(), 0);
                check(t.getId() > prev, "нарушен порядок поступления внутри источника");
                lastStartedId.put(t.getSourceId(), t.getId());
            }
            // инвариант pending = в_буфере_из_пакета + в_работе
            if (src != -1) {
                int waiting = 0;
                for (Task t : b.snapshot()) if (members.contains(t)) waiting++;
                check(sd.getActiveBatchPendingCount() == waiting + inService.size(), "pending != waiting + busy; pending=" + sd.getActiveBatchPendingCount() + " waiting=" + waiting + " busy=" + inService.size());
                for (Task t : inService) check(members.contains(t), "в работе заявка не из пакета");
                // поздняя заявка того же источника в буфере, не из пакета
                for (Task t : b.snapshot()) if (t.getSourceId() == src && !members.contains(t)) lateSameSourceSeen++;
            } else {
                check(inService.isEmpty() || false, "нет активного пакета, но курьеры заняты");
            }
            // закрытие пакета ровно когда все члены завершены
            if (src == -1 && activeSrc != -1 || (src == -1 && formedNow)) { /* закрыт на этом шаге */ }
            if (src == -1) {
                for (Task t : members) check(t.getStatus() == TaskStatus.COMPLETED, "пакет закрыт, а заявка не завершена: " + t + " " + t.getStatus());
                members.clear();
            }
            // идея простоя: есть свободный курьер, буфер не пуст
            boolean freeCourier = false; for (Courier c : cs) if (c.isFree()) freeCourier = true;
            if (freeCourier && !b.isEmpty()) {
                check(src != -1, "свободный курьер и непустой буфер без активного пакета");
                for (Task t : b.snapshot()) check(!members.contains(t), "курьер свободен, а заявка пакета ждёт");
                idleSeen++;
            }
            alreadyProcessing.addAll(newlyStarted);
            activeSrc = src;
            for (Task t : b.snapshot()) check(t.getStatus() == TaskStatus.IN_BUFFER, "статус в буфере");
        }
        if (batchesThisRun > 1) multiBatch++;
        StatisticsCollector st = e.getStatistics();
        int total = StatisticsCollector.TOTAL;
        check(st.getGeneratedCount(total) == limit, "сгенерировано != лимит: " + st.getGeneratedCount(total));
        check(st.getGeneratedCount(total) == st.getRejectedCount(total) + st.getCompletedCount(total), "generated != rejected + completed");
        rejectsSeen += st.getRejectedCount(total);
        check(e.getBuffer().isEmpty(), "буфер не пуст в конце");
        for (Courier c : cs) { check(c.isFree(), "курьер занят в конце"); check(st.getCourierUtilization(c.getId()) <= 1.0000001, "загрузка > 1"); }
        check(st.getAverageWaitingTime(total) >= 0, "отриц. ожидание");
        // сумма занятости по курьерам = суммарное время обслуживания
        double busy = 0; for (Courier c : cs) busy += c.getTotalBusyTime();
        double svc = st.getAverageServiceTime(total) * st.getCompletedCount(total);
        check(Math.abs(busy - svc) < 1e-6, "время занятости != суммарное обслуживание");
        // T_преб = T_БП + T_обсл
        check(Math.abs(st.getAverageSystemTime(total) - (st.getAverageWaitingTime(total) + st.getAverageServiceTime(total))) < 1e-9, "T_преб != T_БП + T_обсл");
        // время обслуживания в границах ПЗ2
        for (Source s : e.getSources()) check(st.getAverageServiceTime(s.getId()) == 0 || (st.getAverageServiceTime(s.getId()) >= tmin - 1e-9 && st.getAverageServiceTime(s.getId()) <= tmax + 1e-9), "обслуживание вне [Tmin;Tmax]");
    }

    public static void main(String[] a) throws Exception {
        Random r = new Random(7);
        int runs = 0;
        for (long seed = 1; seed <= 400; seed++) {
            int buf = 1 + r.nextInt(5);
            int cour = 1 + r.nextInt(4);
            double[] means = { 1 + r.nextDouble() * 8, 1 + r.nextDouble() * 8, 1 + r.nextDouble() * 8 };
            double tmin = 1 + r.nextDouble() * 3;
            double tmax = tmin + r.nextDouble() * 6;
            run(seed, buf, cour, means, tmin, tmax, 30 + r.nextInt(200));
            runs++;
        }
        java.io.PrintStream out = new java.io.PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8);
        out.println("ПРОГОНОВ: " + runs + " — все инварианты выполнены");
        out.println("покрытие: партий сформировано=" + batchesFormed + ", прогонов с >1 партией=" + multiBatch
                + ", шагов с простоем курьера=" + idleSeen + ", поздних заявок того же источника при активной партии=" + lateSameSourceSeen
                + ", отказов=" + rejectsSeen);
    }
}
