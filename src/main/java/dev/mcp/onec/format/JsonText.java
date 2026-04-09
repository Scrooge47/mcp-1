package dev.mcp.onec.format;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.util.Iterator;
import java.util.Map;

/** Fallback: compact human-readable JSON for AI. */
public final class JsonText {

    private static final ObjectMapper PRETTY = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private JsonText() {}

    public static String pretty(JsonNode node) {
        if (node == null || node.isNull()) {
            return "(empty)";
        }
        try {
            return PRETTY.writeValueAsString(node);
        } catch (Exception e) {
            return node.toString();
        }
    }

    public static void appendObjectLines(StringBuilder sb, JsonNode obj, int indent) {
        if (obj == null || !obj.isObject()) {
            return;
        }
        String pad = "  ".repeat(indent);
        Iterator<Map.Entry<String, JsonNode>> it = obj.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            JsonNode v = e.getValue();
            if (v.isObject() || v.isArray()) {
                sb.append(pad).append(e.getKey()).append(":\n");
                if (v.isObject()) {
                    appendObjectLines(sb, v, indent + 1);
                } else {
                    sb.append(pad).append("  ").append(summarizeArray(v)).append("\n");
                }
            } else {
                sb.append(pad).append(e.getKey()).append(": ").append(textValue(v)).append("\n");
            }
        }
    }

    private static String summarizeArray(JsonNode arr) {
        return "[ " + arr.size() + " item(s) ] — see JSON detail below\n" + pretty(arr);
    }

    public static String textValue(JsonNode n) {
        if (n == null || n.isNull()) {
            return "";
        }
        if (n.isTextual()) {
            return n.asText();
        }
        if (n.isBoolean() || n.isNumber()) {
            return n.asText();
        }
        return n.toString();
    }
}
