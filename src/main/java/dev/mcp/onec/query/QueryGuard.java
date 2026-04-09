package dev.mcp.onec.query;

/**
 * Allows only read-only queries (Latin or Russian keyword).
 */
public final class QueryGuard {

    private QueryGuard() {}

    public static boolean isSelectOnly(String query) {
        if (query == null) {
            return false;
        }
        String t = query.stripLeading();
        if (t.isEmpty()) {
            return false;
        }
        String lower = t.toLowerCase();
        return lower.startsWith("select") || lower.startsWith("выбрать");
    }

    public static String validationError() {
        return "Only SELECT / ВЫБРАТЬ queries are allowed.";
    }
}
