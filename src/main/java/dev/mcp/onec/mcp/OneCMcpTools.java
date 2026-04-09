package dev.mcp.onec.mcp;

import dev.mcp.onec.format.ConfigInfoFormatter;
import dev.mcp.onec.format.FormStructureFormatter;
import dev.mcp.onec.format.MetadataTreeFormatter;
import dev.mcp.onec.format.ObjectStructureFormatter;
import dev.mcp.onec.format.QueryResultFormatter;
import dev.mcp.onec.http.OneCHttpClient;
import dev.mcp.onec.lucene.CodeSearchService;
import dev.mcp.onec.query.QueryGuard;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

@Service
public class OneCMcpTools {

    private final OneCHttpClient http;
    private final CodeSearchService codeSearch;

    public OneCMcpTools(OneCHttpClient http, CodeSearchService codeSearch) {
        this.http = http;
        this.codeSearch = codeSearch;
    }

    @Tool(name = "get_metadata_tree", description = "Returns 1C metadata tree as readable text (HTTP GET /metadata).")
    public String get_metadata_tree() {
        if (!http.isConfigured()) {
            return notConfigured();
        }
        try {
            return MetadataTreeFormatter.format(http.getMetadata());
        } catch (Exception e) {
            return error(e);
        }
    }

    @Tool(
            name = "get_object_structure",
            description = "Returns structure of a metadata object: attributes, tabular sections (HTTP GET /object/{type}/{name}).")
    public String get_object_structure(
            @ToolParam(description = "Metadata type, e.g. Catalogs, Documents") String type,
            @ToolParam(description = "Object name") String name) {
        if (!http.isConfigured()) {
            return notConfigured();
        }
        if (blank(type) || blank(name)) {
            return "Parameters 'type' and 'name' are required.";
        }
        try {
            return ObjectStructureFormatter.format(http.getObject(type.strip(), name.strip()));
        } catch (Exception e) {
            return error(e);
        }
    }

    @Tool(
            name = "get_form_structure",
            description = "Returns form structure: attributes, commands, items (HTTP GET /form/{ownerType}/{ownerName}/{formName}).")
    public String get_form_structure(
            @ToolParam(description = "Owner metadata type") String ownerType,
            @ToolParam(description = "Owner object name") String ownerName,
            @ToolParam(description = "Form name") String formName) {
        if (!http.isConfigured()) {
            return notConfigured();
        }
        if (blank(ownerType) || blank(ownerName) || blank(formName)) {
            return "Parameters 'ownerType', 'ownerName', and 'formName' are required.";
        }
        try {
            return FormStructureFormatter.format(
                    http.getForm(ownerType.strip(), ownerName.strip(), formName.strip()));
        } catch (Exception e) {
            return error(e);
        }
    }

    @Tool(name = "get_configuration_info", description = "Returns configuration name, version, vendor (HTTP GET /config).")
    public String get_configuration_info() {
        if (!http.isConfigured()) {
            return notConfigured();
        }
        try {
            return ConfigInfoFormatter.format(http.getConfig());
        } catch (Exception e) {
            return error(e);
        }
    }

    @Tool(
            name = "execute_query",
            description = "Runs a read-only query against 1C (HTTP POST /query). Only SELECT / ВЫБРАТЬ is allowed.")
    public String execute_query(@ToolParam(description = "Query text in 1C query language") String query) {
        if (!http.isConfigured()) {
            return notConfigured();
        }
        if (blank(query)) {
            return "Parameter 'query' is required.";
        }
        if (!QueryGuard.isSelectOnly(query)) {
            return QueryGuard.validationError();
        }
        try {
            return QueryResultFormatter.format(http.postQuery(query));
        } catch (Exception e) {
            return error(e);
        }
    }

    @Tool(
            name = "search_code",
            description = "Search in configuration dump (.bsl only). Requires --dump. Modes: smart (Lucene BM25), exact, regex.")
    public String search_code(
            @ToolParam(description = "Search text or regex pattern") String query,
            @ToolParam(description = "smart | exact | regex", required = false) String mode,
            @ToolParam(description = "Max results (default 20)", required = false) Integer limit) {
        int lim = limit == null ? 20 : limit;
        return codeSearch.search(query, mode, lim);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String notConfigured() {
        return "1C HTTP API is not configured. Start the server with --base <http://host/base> pointing to the published HTTP service.";
    }

    private static String error(Throwable e) {
        return "Request failed: " + e.getMessage();
    }
}
