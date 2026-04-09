package dev.mcp.onec.http;

import static org.assertj.core.api.Assertions.assertThat;

import dev.mcp.onec.mcp.OneCMcpTools;
import java.util.Objects;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Проверка доступа к <strong>живой</strong> публикации 1С по HTTP.
 *
 * <p>Не запускается в CI по умолчанию. Перед прогоном задайте переменную окружения:
 *
 * <pre>
 * ONEC_TEST_BASE_URL=http://host/base/hs/your_mcp_service
 * ONEC_TEST_HTTP_USER=login
 * ONEC_TEST_HTTP_PASSWORD=secret
 * </pre>
 *
 * <p>Последние две — только если у публикации 1С включена Basic-аутентификация.
 *
 * <p>В IDEA: Run → Edit Configurations → JUnit / Maven → Environment → добавить переменные.
 */
@EnabledIfEnvironmentVariable(named = "ONEC_TEST_BASE_URL", matches = ".+")
@SpringBootTest(
        properties = {
            "spring.ai.mcp.server.enabled=false",
            "spring.main.web-application-type=none",
            "app.onec.dump-dir=",
            "app.onec.reindex=false"
        })
class OneCHttpClientLiveIntegrationTest {

    @DynamicPropertySource
    static void registerLiveBaseUrl(DynamicPropertyRegistry registry) {
        registry.add("app.onec.base-url", () -> stripTrailingSlash(System.getenv("ONEC_TEST_BASE_URL").strip()));
        Optional.ofNullable(System.getenv("ONEC_TEST_HTTP_USER"))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .ifPresent(
                        user -> {
                            registry.add("app.onec.http-user", () -> user);
                            registry.add(
                                    "app.onec.http-password",
                                    () -> Objects.toString(System.getenv("ONEC_TEST_HTTP_PASSWORD"), ""));
                        });
    }

    private static String stripTrailingSlash(String url) {
        if (url == null || url.isEmpty()) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    @Autowired
    OneCHttpClient oneCHttpClient;

    @Autowired
    OneCMcpTools oneCMcpTools;

    @Test
    void metadata_http_ok_and_returnsJson() throws Exception {
        assertThat(oneCHttpClient.isConfigured()).isTrue();

        var node = oneCHttpClient.getMetadata();

        assertThat(node).isNotNull();
        assertThat(node.isNull()).isFalse();
    }

    @Test
    void get_metadata_tree_tool_doesNotReportFailure() {
        String text = oneCMcpTools.get_metadata_tree();

        assertThat(text).isNotBlank();
        assertThat(text).doesNotContain("1C HTTP API is not configured");
        assertThat(text).doesNotStartWith("Request failed:");
    }
}
