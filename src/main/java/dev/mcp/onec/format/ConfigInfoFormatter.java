package dev.mcp.onec.format;

import com.fasterxml.jackson.databind.JsonNode;

public final class ConfigInfoFormatter {

    private ConfigInfoFormatter() {}

    public static String format(JsonNode cfg) {
        if (cfg == null || cfg.isNull()) {
            return "(no configuration info)";
        }
        if (!cfg.isObject()) {
            return JsonText.pretty(cfg);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Configuration\n\n");
        line(sb, "Name / Имя", firstOf(cfg, "name", "Name", "Имя", "configurationName"));
        line(sb, "Synonym", firstOf(cfg, "synonym", "Synonym", "Синоним"));
        line(sb, "Version", firstOf(cfg, "version", "Version", "Версия"));
        line(sb, "Vendor", firstOf(cfg, "vendor", "Vendor", "Поставщик"));
        line(sb, "Compatibility mode", firstOf(cfg, "compatibilityMode", "CompatibilityMode"));
        if (sb.length() < 40) {
            JsonText.appendObjectLines(sb, cfg, 0);
        }
        sb.append("\n--- JSON ---\n").append(JsonText.pretty(cfg));
        return sb.toString();
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) {
            sb.append("- ").append(label).append(": ").append(value).append("\n");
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
}
