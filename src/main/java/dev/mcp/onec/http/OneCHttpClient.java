package dev.mcp.onec.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.mcp.onec.config.AppProperties;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class OneCHttpClient {

    private static final Duration TIMEOUT = Duration.ofMinutes(5);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    /** {@code Authorization: Basic …} or {@code null} when credentials are not set. */
    private final String authorizationHeader;

    public OneCHttpClient(ObjectMapper objectMapper, AppProperties properties) {
        this.objectMapper = objectMapper;
        this.baseUrl = normalizeBase(properties.baseUrl());
        this.authorizationHeader = buildBasicAuthHeader(properties.httpUser(), properties.httpPassword());
    }

    public boolean isConfigured() {
        return !baseUrl.isBlank();
    }

    public JsonNode getMetadata() throws IOException, InterruptedException {
        return getJson("/metadata");
    }

    public JsonNode getObject(String type, String name) throws IOException, InterruptedException {
        return getJson("/object/" + enc(type) + "/" + enc(name));
    }

    public JsonNode getForm(String ownerType, String ownerName, String formName)
            throws IOException, InterruptedException {
        return getJson("/form/" + enc(ownerType) + "/" + enc(ownerName) + "/" + enc(formName));
    }

    public JsonNode getConfig() throws IOException, InterruptedException {
        return getJson("/config");
    }

    public JsonNode postQuery(String query) throws IOException, InterruptedException {
        String body = objectMapper.createObjectNode().put("query", query).toString();
        HttpRequest.Builder b = newRequestBuilder(URI.create(baseUrl + "/query"))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        return sendJson(b.build());
    }

    private JsonNode getJson(String pathAndQuery) throws IOException, InterruptedException {
        HttpRequest request = newRequestBuilder(URI.create(baseUrl + pathAndQuery)).GET().build();
        return sendJson(request);
    }

    private HttpRequest.Builder newRequestBuilder(URI uri) {
        HttpRequest.Builder b = HttpRequest.newBuilder().uri(uri).timeout(TIMEOUT);
        if (authorizationHeader != null) {
            b.header("Authorization", authorizationHeader);
        }
        return b;
    }

    private JsonNode sendJson(HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        int code = response.statusCode();
        if (code < 200 || code >= 300) {
            throw new IllegalStateException("HTTP " + code + ": " + truncate(response.body(), 2000));
        }
        String raw = response.body();
        if (raw == null || raw.isBlank()) {
            return objectMapper.nullNode();
        }
        return objectMapper.readTree(raw);
    }

    private static String enc(String segment) {
        return URLEncoder.encode(Objects.requireNonNull(segment), StandardCharsets.UTF_8)
                .replace("+", "%20");
    }

    private static String normalizeBase(String base) {
        if (base == null || base.isBlank()) {
            return "";
        }
        String b = base.strip();
        if (b.endsWith("/")) {
            return b.substring(0, b.length() - 1);
        }
        return b;
    }

    /**
     * RFC 7617-style Basic credentials; UTF-8 for user:password before Base64 (suitable for typical 1C HTTP services).
     */
    private static String buildBasicAuthHeader(String user, String password) {
        if (user == null || user.isBlank()) {
            return null;
        }
        String pass = password == null ? "" : password;
        String token = user.strip() + ":" + pass;
        String b64 = Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
        return "Basic " + b64;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
