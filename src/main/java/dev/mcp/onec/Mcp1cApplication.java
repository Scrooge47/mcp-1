package dev.mcp.onec;

import dev.mcp.onec.cli.CliArguments;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class Mcp1cApplication {

    private static final Logger log = LoggerFactory.getLogger(Mcp1cApplication.class);

    public static void main(String[] args) {
        CliArguments cli = CliArguments.parse(args);
        Map<String, Object> defaults = new HashMap<>();
        defaults.put("app.onec.base-url", cli.baseUrl());
        defaults.put("app.onec.dump-dir", cli.dumpDir());
        defaults.put("app.onec.reindex", cli.reindex());
        defaults.put("app.onec.http-user", cli.httpUser());
        defaults.put("app.onec.http-password", cli.httpPassword());
        defaults.put("spring.ai.mcp.server.stdio", true);

        SpringApplication app = new SpringApplication(Mcp1cApplication.class);
        app.setDefaultProperties(defaults);
        app.setLogStartupInfo(false);
        log.info(
                "Starting MCP 1C server (baseUrl set: {}, dumpDir set: {}, httpBasic set: {})",
                !cli.baseUrl().isBlank(),
                !cli.dumpDir().isBlank(),
                !cli.httpUser().isBlank());
        app.run(cli.filteredSpringArgs());
    }
}
