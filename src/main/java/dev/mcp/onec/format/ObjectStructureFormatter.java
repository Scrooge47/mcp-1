package dev.mcp.onec.format;

import com.fasterxml.jackson.databind.JsonNode;

public final class ObjectStructureFormatter {

    private ObjectStructureFormatter() {}

    public static String format(JsonNode obj) {
        if (obj == null || obj.isNull()) {
            return "(no object)";
        }
        StringBuilder sb = new StringBuilder();
        if (obj.isObject()) {
            line(sb, "Name", firstOf(obj, "name", "Name", "Имя"));
            line(sb, "Synonym", firstOf(obj, "synonym", "Synonym", "Синоним"));
            appendSection(sb, "Attributes / Реквизиты", obj.get("attributes"), obj.get("Attributes"), obj.get("Реквизиты"));
            appendSection(sb, "Tabular sections / Табличные части", obj.get("tabularSections"), obj.get("tabular_sections"), obj.get("ТабличныеЧасти"));
            if (sb.length() > 0) {
                sb.append("\n--- Full JSON ---\n").append(JsonText.pretty(obj));
                return sb.toString().stripLeading();
            }
        }
        return "Object structure\n\n" + JsonText.pretty(obj);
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
            if (n != null && !n.isNull() && n.size() > 0) {
                sb.append("\n").append(title).append("\n");
                if (n.isArray()) {
                    for (JsonNode item : n) {
                        sb.append("- ").append(describeItem(item)).append("\n");
                    }
                } else if (n.isObject()) {
                    JsonText.appendObjectLines(sb, n, 0);
                } else {
                    sb.append(JsonText.textValue(n)).append("\n");
                }
                return;
            }
        }
    }

    private static String describeItem(JsonNode item) {
        if (item.isTextual()) {
            return item.asText();
        }
        if (item.isObject()) {
            String name = firstOf(item, "name", "Name", "Имя");
            String syn = firstOf(item, "synonym", "Synonym", "Синоним");
            String type = firstOf(item, "type", "Type", "Тип");
            StringBuilder b = new StringBuilder();
            if (!name.isBlank()) {
                b.append(name);
            }
            if (!syn.isBlank()) {
                b.append(b.length() > 0 ? " — " : "").append(syn);
            }
            if (!type.isBlank()) {
                if (b.length() > 0) {
                    b.append(" (").append(type).append(")");
                } else {
                    b.append(type);
                }
            }
            return !b.isEmpty() ? b.toString() : JsonText.pretty(item);
        }
        return item.toString();
    }
}
