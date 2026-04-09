package dev.mcp.onec.cli;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses {@code --base}, {@code --dump}, {@code --reindex}, optional HTTP Basic {@code --http-user} /
 * {@code --http-password}, and forwards the rest to Spring Boot.
 */
public final class CliArguments {

    private final String baseUrl;
    private final String dumpDir;
    private final boolean reindex;
    private final String httpUser;
    private final String httpPassword;
    private final String[] filteredSpringArgs;

    private CliArguments(
            String baseUrl,
            String dumpDir,
            boolean reindex,
            String httpUser,
            String httpPassword,
            String[] filteredSpringArgs) {
        this.baseUrl = baseUrl;
        this.dumpDir = dumpDir;
        this.reindex = reindex;
        this.httpUser = httpUser;
        this.httpPassword = httpPassword;
        this.filteredSpringArgs = filteredSpringArgs;
    }

    public static CliArguments parse(String[] args) {
        String base = "";
        String dump = "";
        boolean reindex = false;
        String httpUser = "";
        String httpPassword = "";
        List<String> rest = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if ("--base".equals(a) && i + 1 < args.length) {
                base = args[++i];
            } else if (a.startsWith("--base=")) {
                base = a.substring("--base=".length());
            } else if ("--dump".equals(a) && i + 1 < args.length) {
                dump = args[++i];
            } else if (a.startsWith("--dump=")) {
                dump = a.substring("--dump=".length());
            } else if ("--http-user".equals(a) && i + 1 < args.length) {
                httpUser = args[++i];
            } else if (a.startsWith("--http-user=")) {
                httpUser = a.substring("--http-user=".length());
            } else if ("--http-password".equals(a) && i + 1 < args.length) {
                httpPassword = args[++i];
            } else if (a.startsWith("--http-password=")) {
                httpPassword = a.substring("--http-password=".length());
            } else if ("--reindex".equals(a)) {
                reindex = true;
            } else if ("--no-reindex".equals(a)) {
                reindex = false;
            } else {
                rest.add(a);
            }
        }
        return new CliArguments(
                base.strip(),
                dump.strip(),
                reindex,
                httpUser.strip(),
                httpPassword,
                rest.toArray(String[]::new));
    }

    public String baseUrl() {
        return baseUrl;
    }

    public String dumpDir() {
        return dumpDir;
    }

    public boolean reindex() {
        return reindex;
    }

    public String httpUser() {
        return httpUser;
    }

    public String httpPassword() {
        return httpPassword;
    }

    public String[] filteredSpringArgs() {
        return filteredSpringArgs;
    }
}
