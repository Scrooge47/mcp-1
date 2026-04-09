package dev.mcp.onec.format;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;

public final class MetadataTreeFormatter {

    private MetadataTreeFormatter() {}

    public static String format(JsonNode root) {
        if (root == null || root.isNull()) {
            return "(no metadata)";
        }
        if (root.isObject()) {
            TreeMap<String, Integer> counts = new TreeMap<>();
            Iterator<Map.Entry<String, JsonNode>> it = root.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                counts.put(e.getKey(), countItems(e.getValue()));
            }
            if (!counts.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                sb.append("Metadata tree (by category, object count)\n\n");
                int total = 0;
                for (Map.Entry<String, Integer> e : counts.entrySet()) {
                    sb.append("- ").append(e.getKey()).append(": ").append(e.getValue()).append("\n");
                    total += e.getValue();
                }
                sb.append("\nTotal objects (approx.): ").append(total).append("\n");
                return sb.toString();
            }
        }
        return "Metadata (raw)\n\n" + JsonText.pretty(root);
    }

    private static int countItems(JsonNode n) {
        if (n == null || n.isNull()) {
            return 0;
        }
        if (n.isArray()) {
            return n.size();
        }
        if (n.isObject()) {
            int c = 0;
            Iterator<JsonNode> it = n.elements();
            while (it.hasNext()) {
                JsonNode ch = it.next();
                if (ch.isArray()) {
                    c += ch.size();
                } else if (ch.isObject()) {
                    c += ch.size();
                } else {
                    c += 1;
                }
            }
            return Math.max(c, n.size());
        }
        return 1;
    }
}
