package ru.spbstu.smo;

import java.util.ArrayList;
import java.util.List;

/** Простая текстовая таблица с рамкой из ASCII-символов. */
public class TextTable {
    private final String[] header;
    private final List<String[]> rows = new ArrayList<>();

    public TextTable(String... header) {
        this.header = header;
    }

    public void addRow(String... cells) {
        rows.add(cells);
    }

    public String render() {
        int cols = header.length;
        int[] width = new int[cols];
        for (int c = 0; c < cols; c++) {
            width[c] = header[c].length();
        }
        for (String[] row : rows) {
            for (int c = 0; c < cols; c++) {
                String cell = c < row.length ? row[c] : "";
                width[c] = Math.max(width[c], cell.length());
            }
        }
        StringBuilder sb = new StringBuilder();
        String line = separator(width);
        sb.append(line).append('\n');
        sb.append(formatRow(header, width)).append('\n');
        sb.append(line).append('\n');
        for (String[] row : rows) {
            sb.append(formatRow(row, width)).append('\n');
        }
        sb.append(line).append('\n');
        return sb.toString();
    }

    private static String separator(int[] width) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : width) {
            for (int i = 0; i < w + 2; i++) {
                sb.append('-');
            }
            sb.append('+');
        }
        return sb.toString();
    }

    private static String formatRow(String[] cells, int[] width) {
        StringBuilder sb = new StringBuilder("|");
        for (int c = 0; c < width.length; c++) {
            String cell = c < cells.length ? cells[c] : "";
            sb.append(' ').append(cell);
            for (int i = cell.length(); i < width[c]; i++) {
                sb.append(' ');
            }
            sb.append(" |");
        }
        return sb.toString();
    }
}
