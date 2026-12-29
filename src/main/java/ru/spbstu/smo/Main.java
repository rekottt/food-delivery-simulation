package ru.spbstu.smo;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Точка входа. Вариант 9: ИБ, ИЗ1, ПЗ2, Д1ОЗ2, Д1ОО5, Д2П1, Д2Б5, ОР1, ОД3.
 * Режим 1 — пошаговый (календарь событий и состояние), режим 2 — автоматический (сводная таблица).
 */
public class Main {
    public static void main(String[] args) throws Exception {
        PrintStream out = new PrintStream(System.out, true, "UTF-8");
        Scanner in = new Scanner(System.in, StandardCharsets.UTF_8);
        ConsoleView view = new ConsoleView(out);

        out.println("Система распределения заказов сервиса доставки еды — вариант 9");
        out.println("Режимы: 1 — пошаговый, 2 — автоматический");
        int mode = (int) readNumber(in, out, "Режим", 1, 1, 2);

        SimulationConfig cfg = new SimulationConfig();
        out.println("Параметры (Enter — значение по умолчанию):");
        cfg.setBufferCapacity((int) readNumber(in, out, "Размер буфера", cfg.getBufferCapacity(), 1, 1000));
        cfg.setCourierCount((int) readNumber(in, out, "Число курьеров", cfg.getCourierCount(), 1, 100));
        double[] defaults = cfg.getMeanIntervals();
        double[] means = new double[defaults.length];
        for (int i = 0; i < means.length; i++) {
            means[i] = readNumber(in, out, "Средний интервал между заявками, источник " + (i + 1) + " ("
                    + SimulationConfig.sourceName(i + 1) + ")", defaults[i], 0.0001, 1e9);
        }
        cfg.setMeanIntervals(means);
        double tMin = readNumber(in, out, "Tmin обслуживания", cfg.getMinServiceTime(), 0, 1e9);
        double tMax = readNumber(in, out, "Tmax обслуживания", Math.max(cfg.getMaxServiceTime(), tMin), tMin, 1e9);
        cfg.setMinServiceTime(tMin);
        cfg.setMaxServiceTime(tMax);
        cfg.setSeed((long) readNumber(in, out, "Начальное значение генератора (seed)", cfg.getSeed(), 0, 1e12));
        int defaultLimit = mode == 1 ? 15 : 1000;
        cfg.setGenerationLimit((int) readNumber(in, out,
                "Сколько заявок сгенерировать всего (0 — без ограничения)", defaultLimit, 0, 10_000_000));

        SimulationEngine engine = new SimulationEngine(cfg);
        engine.initialize();

        if (mode == 2) {
            if (cfg.getGenerationLimit() == 0) {
                out.println("Для автоматического режима нужно ограничение числа заявок.");
                return;
            }
            engine.runToCompletion();
            view.printSummary(engine);
            return;
        }
        runStepMode(engine, cfg, view, in, out);
    }

    private static void runStepMode(SimulationEngine engine, SimulationConfig cfg, ConsoleView view,
                                    Scanner in, PrintStream out) {
        view.printInitial(engine, cfg);
        out.println();
        out.println("Команды: Enter — следующий шаг, число N — выполнить N шагов, "
                + "j — весь журнал, f — довести до конца и показать результаты, q — выход");
        while (true) {
            out.print("> ");
            out.flush();
            if (!in.hasNextLine()) {
                return;
            }
            String cmd = in.nextLine().trim();
            if (cmd.equalsIgnoreCase("q")) {
                return;
            }
            if (cmd.equalsIgnoreCase("j")) {
                view.printJournal(engine.getJournal().all());
                continue;
            }
            if (cmd.equalsIgnoreCase("f")) {
                engine.runToCompletion();
                view.printSummary(engine);
                return;
            }
            int steps = 1;
            if (!cmd.isEmpty()) {
                try {
                    steps = Integer.parseInt(cmd);
                } catch (NumberFormatException e) {
                    out.println("Неизвестная команда");
                    continue;
                }
            }
            boolean progressed = false;
            for (int i = 0; i < steps; i++) {
                if (!engine.step()) {
                    break;
                }
                progressed = true;
            }
            if (!progressed) {
                out.println("Календарь событий пуст — моделирование завершено.");
                view.printSummary(engine);
                return;
            }
            view.printStep(engine);
        }
    }

    private static double readNumber(Scanner in, PrintStream out, String prompt, double def,
                                     double min, double max) {
        while (true) {
            String shown = def == Math.rint(def) ? String.valueOf((long) def) : String.valueOf(def);
            out.print(prompt + " [" + shown + "]: ");
            out.flush();
            if (!in.hasNextLine()) {
                return def;
            }
            String line = in.nextLine().trim().replace(',', '.');
            if (line.isEmpty()) {
                return def;
            }
            try {
                double v = Double.parseDouble(line);
                if (v >= min && v <= max) {
                    return v;
                }
            } catch (NumberFormatException ignored) {
                // повторим запрос
            }
            out.println("Некорректное значение, допустимо от " + min + " до " + max);
        }
    }
}
