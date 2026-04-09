package dev.mcp.onec.format;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class QueryResultFormatter {

    private QueryResultFormatter() {}

    public static String format(JsonNode data) {
        if (data == null || data.isNull()) {
            return "(empty result)";
        }
        if (data.isArray()) {
            return formatTableFromArray(data);
        }
        if (data.isObject()) {
            if (data.has("rows") && data.has("columns")) {
                return formatRowsColumns(data.get("columns"), data.get("rows"));
            }
            if (data.has("data") && data.get("data").isArray()) {
                return formatTableFromArray(data.get("data"));
            }
            return "Query result (object)\n\n" + JsonText.pretty(data);
        }
        return JsonText.textValue(data);
    }

    private static String formatTableFromArray(JsonNode rows) {
        if (rows.isEmpty()) {
            return "No rows.";
        }
        JsonNode first = rows.get(0);
        if (first != null && first.isObject()) {
            List<String> cols = new ArrayList<>();
            Iterator<String> it = first.fieldNames();
            while (it.hasNext()) {
                cols.add(it.next());
            }
            return markdownTable(cols, rows);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("| # | value |\n|---|------|\n");
        for (int i = 0; i < rows.size(); i++) {
            sb.append("| ").append(i + 1).append(" | ").append(escapeCell(JsonText.textValue(rows.get(i)))).append(" |\n");
        }
        return sb.toString().stripTrailing();
    }

    private static String formatRowsColumns(JsonNode columnsNode, JsonNode rowsNode) {
        List<String> cols = new ArrayList<>();
        if (columnsNode != null && columnsNode.isArray()) {
            for (JsonNode c : columnsNode) {
                cols.add(JsonText.textValue(c));
            }
        }
        if (cols.isEmpty() && rowsNode.isArray() && rowsNode.size() > 0 && rowsNode.get(0).isObject()) {
            rowsNode.get(0).fieldNames().forEachRemaining(cols::add);
        }
        return markdownTable(cols, rowsNode);
    }

    private static String markdownTable(List<String> columns, JsonNode rows) {
        if (columns.isEmpty()) {
            return JsonText.pretty(rows);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("| ");
        for (String c : columns) {
            sb.append(escapeCell(c)).append(" | ");
        }
        sb.append("\n| ");
        sb.append("--- | ".repeat(columns.size()));
        sb.append("\n");
        if (rows != null && rows.isArray()) {
            for (JsonNode row : rows) {
                sb.append("| ");
                for (String col : columns) {
                    String cell = "";
                    if (row.isObject() && row.has(col)) {
                        cell = JsonText.textValue(row.get(col));
                    }
                    sb.append(escapeCell(cell)).append(" | ");
                }
                sb.append("\n");
            }
        }
        int n = rows != null && rows.isArray() ? rows.size() : 0;
        sb.append("\n_Rows: ").append(n).append("_\n");
        return sb.toString().stripTrailing();
    }

    private static String escapeCell(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("|", "\\|").replace("\r\n", " ").replace("\n", " ").replace("\r", " ");
    }
}
