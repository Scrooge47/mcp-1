package dev.mcp.onec.format;

import com.fasterxml.jackson.databind.JsonNode;

public final class FormStructureFormatter {

    private FormStructureFormatter() {}

    public static String format(JsonNode form) {
        if (form == null || form.isNull()) {
            return "(no form)";
        }
        if (!form.isObject()) {
            return JsonText.pretty(form);
        }
        StringBuilder sb = new StringBuilder();
        line(sb, "Form", firstOf(form, "name", "Name", "Имя"));
        appendSection(sb, "Attributes / Реквизиты", form.get("attributes"), form.get("Attributes"), form.get("Реквизиты"));
        appendSection(sb, "Commands / Команды", form.get("commands"), form.get("Commands"), form.get("Команды"));
        appendSection(sb, "Items / Элементы", form.get("items"), form.get("Items"), form.get("Элементы"), form.get("childItems"));
        sb.append("\n--- Full JSON ---\n").append(JsonText.pretty(form));
        return sb.toString().stripLeading();
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) {
            sb.append(label).append(": ").append(value).append("\n");
        }
    }

    private static String firstOf(JsonNode o, String... keys) {
        for (String k : keys) {
            if (o.has(k) && !o.get(k).isNull()) {
                return JsonText.textValue(o.get(k));
            }
        }
        return "";
    }

    private static void appendSection(StringBuilder sb, String title, JsonNode... candidates) {
        for (JsonNode n : candidates) {
            if (n != null && !n.isNull() && !isEmpty(n)) {
                sb.append("\n").append(title).append("\n");
                if (n.isArray()) {
                    for (JsonNode item : n) {
                        sb.append("- ").append(FormStructureFormatter.describeItem(item)).append("\n");
                    }
                } else {
                    JsonText.appendObjectLines(sb, n, 0);
                }
                return;
            }
        }
    }

    private static boolean isEmpty(JsonNode n) {
        return n.isArray() && n.size() == 0 || n.isObject() && n.size() == 0;
    }

    private static String describeItem(JsonNode item) {
        if (item.isTextual()) {
            return item.asText();
        }
        if (item.isObject()) {
            String name = firstOf(item, "name", "Name", "Имя", "id", "Id");
            String kind = firstOf(item, "type", "Type", "Тип", "kind", "Kind");
            StringBuilder b = new StringBuilder();
            if (!name.isBlank()) {
                b.append(name);
            }
            if (!kind.isBlank()) {
                if (b.length() > 0) {
                    b.append(" [").append(kind).append("]");
                } else {
                    b.append(kind);
                }
            }
            return !b.isEmpty() ? b.toString() : JsonText.pretty(item);
        }
        return item.toString();
    }
}
