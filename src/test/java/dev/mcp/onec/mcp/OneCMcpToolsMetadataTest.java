package dev.mcp.onec.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import dev.mcp.onec.http.OneCHttpClient;
import java.io.IOException;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(
        properties = {
            "spring.ai.mcp.server.enabled=false",
            "spring.main.web-application-type=none",
            "app.onec.dump-dir=",
            "app.onec.reindex=false"
        })
class OneCMcpToolsMetadataTest {

    private static final MockWebServer MOCK_1C = new MockWebServer();

    static {
        try {
            MOCK_1C.start();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void registerBaseUrl(DynamicPropertyRegistry registry) {
        registry.add("app.onec.base-url", () -> "http://127.0.0.1:" + MOCK_1C.getPort());
    }

    @AfterAll
    static void tearDown() throws IOException {
        MOCK_1C.shutdown();
    }

    @Autowired
    OneCMcpTools oneCMcpTools;

    @Autowired
    OneCHttpClient oneCHttpClient;

    @BeforeEach
    void enqueueMetadata() {
        MOCK_1C.enqueue(
                new MockResponse()
                        .setBody(
                                """
                                {"Catalogs":["Номенклатура","Контрагенты"],"Documents":["РеализацияТоваровУслуг"]}\
                                """)
                        .addHeader("Content-Type", "application/json; charset=UTF-8"));
    }

    @Test
    void getMetadata_viaHttpClient_parsesJson() throws Exception {
        var node = oneCHttpClient.getMetadata();

        assertThat(node.path("Catalogs").isArray()).isTrue();
        assertThat(node.path("Catalogs").size()).isEqualTo(2);
        assertThat(node.path("Catalogs").get(0).asText()).isEqualTo("Номенклатура");
    }

    @Test
    void get_metadata_tree_viaTool_returnsFormattedTree() {
        String text = oneCMcpTools.get_metadata_tree();

        assertThat(text).contains("Metadata tree");
        assertThat(text).contains("Catalogs:");
        assertThat(text).contains("Documents:");
    }
}
