package dev.mcp.onec.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.onec")
public record AppProperties(
        String baseUrl,
        String dumpDir,
        boolean reindex,
        /** HTTP Basic user for the 1C published service; empty = no Authorization header. */
        String httpUser,
        /** HTTP Basic password; used only when {@link #httpUser} is non-blank. */
        String httpPassword) {
}
