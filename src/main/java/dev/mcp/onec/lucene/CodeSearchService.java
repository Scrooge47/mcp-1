package dev.mcp.onec.lucene;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.search.PhraseQuery;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class CodeSearchService {

    private static final Logger log = LoggerFactory.getLogger(CodeSearchService.class);

    private final Path dumpRoot;
    private final Path indexDir;
    private final boolean reindexOnStart;
    private Directory directory;
    private String initError;

    public CodeSearchService(dev.mcp.onec.config.AppProperties props) {
        String dump = props.dumpDir() == null ? "" : props.dumpDir().strip();
        if (dump.isEmpty()) {
            this.dumpRoot = null;
            this.indexDir = null;
            this.reindexOnStart = false;
        } else {
            this.dumpRoot = Path.of(dump).toAbsolutePath().normalize();
            this.indexDir = dumpRoot.resolve(".index");
            this.reindexOnStart = props.reindex();
        }
    }

    public boolean isEnabled() {
        return dumpRoot != null;
    }

    public String disabledMessage() {
        return "Code search is disabled: start with --dump <path-to-dump> to enable search_code.";
    }

    @PostConstruct
    public void init() {
        if (dumpRoot == null) {
            return;
        }
        try {
            if (!Files.isDirectory(dumpRoot)) {
                initError = "Dump directory does not exist or is not a directory: " + dumpRoot;
                log.warn(initError);
                return;
            }
            if (reindexOnStart && Files.exists(indexDir)) {
                deleteTree(indexDir);
            }
            Files.createDirectories(indexDir);
            boolean indexMissing;
            try (Directory d = FSDirectory.open(indexDir)) {
                indexMissing = !DirectoryReader.indexExists(d);
            }
            if (indexMissing) {
                LuceneBslIndexer.build(dumpRoot, indexDir);
            }
            this.directory = FSDirectory.open(indexDir);
            log.info("Lucene index ready at {}", indexDir);
        } catch (Exception e) {
            initError = "Failed to initialize code index: " + e.getMessage();
            log.error(initError, e);
        }
    }

    public String search(String query, String mode, int limit) {
        if (dumpRoot == null) {
            return disabledMessage();
        }
        if (initError != null) {
            return initError;
        }
        if (query == null || query.isBlank()) {
            return "Empty query.";
        }
        int cap = Math.max(1, Math.min(limit, 200));
        String m = mode == null ? "smart" : mode.strip().toLowerCase();
        try {
            return switch (m) {
                case "exact" -> searchExact(query, cap);
                case "regex" -> searchRegex(query, cap);
                default -> searchSmart(query, cap);
            };
        } catch (Exception e) {
            log.warn("search_code failed", e);
            return "Search error: " + e.getMessage();
        }
    }

    private String searchSmart(String query, int limit) throws Exception {
        try (Analyzer analyzer = new StandardAnalyzer()) {
            QueryParser parser = new QueryParser("content", analyzer);
            parser.setDefaultOperator(QueryParser.Operator.AND);
            Query q = parser.parse(QueryParser.escape(query));
            return runLucene(q, limit, query, false);
        }
    }

    private String searchExact(String query, int limit) throws Exception {
        try (Analyzer analyzer = new StandardAnalyzer()) {
            List<String> tokens = analyzeTokens(analyzer, query);
            Query q;
            if (tokens.isEmpty()) {
                return "Could not tokenize query for exact mode.";
            }
            if (tokens.size() == 1) {
                q = new TermQuery(new Term("content", tokens.getFirst()));
            } else {
                PhraseQuery.Builder b = new PhraseQuery.Builder();
                for (String t : tokens) {
                    b.add(new Term("content", t));
                }
                q = b.build();
            }
            String out = runLucene(q, limit, query, true);
            if (!out.contains("(no results)") && !out.startsWith("Search error")) {
                return out;
            }
            return scanContains(query, limit);
        }
    }

    private String searchRegex(String query, int limit) throws Exception {
        final Pattern pattern;
        try {
            pattern = Pattern.compile(query);
        } catch (PatternSyntaxException e) {
            return "Invalid regex: " + e.getMessage();
        }
        List<CodeHit> hits = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(dumpRoot)) {
            walk.filter(p -> p.getFileName().toString().endsWith(".bsl"))
                    .sorted(Comparator.comparing(p -> dumpRoot.relativize(p).toString()))
                    .forEach(p -> {
                        if (hits.size() >= limit) {
                            return;
                        }
                        try {
                            String content = BslTextFiles.readText(p);
                            var matcher = pattern.matcher(content);
                            if (matcher.find()) {
                                hits.add(new CodeHit(
                                        BslDocumentPaths.logicalName(dumpRoot, p),
                                        BslDocumentPaths.relativePath(dumpRoot, p),
                                        snippetAround(content, matcher.start(), matcher.end())));
                            }
                        } catch (IOException ignored) {
                            // skip unreadable
                        }
                    });
        }
        return formatHits(hits, "regex");
    }

    private String scanContains(String needle, int limit) throws IOException {
        List<CodeHit> hits = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(dumpRoot)) {
            walk.filter(p -> p.getFileName().toString().endsWith(".bsl"))
                    .sorted(Comparator.comparing(p -> dumpRoot.relativize(p).toString()))
                    .forEach(p -> {
                        if (hits.size() >= limit) {
                            return;
                        }
                        try {
                            String content = BslTextFiles.readText(p);
                            int idx = content.indexOf(needle);
                            if (idx >= 0) {
                                hits.add(new CodeHit(
                                        BslDocumentPaths.logicalName(dumpRoot, p),
                                        BslDocumentPaths.relativePath(dumpRoot, p),
                                        snippetAround(content, idx, idx + needle.length())));
                            }
                        } catch (IOException ignored) {
                            // skip
                        }
                    });
        }
        return formatHits(hits, "exact (contains)");
    }

    private String runLucene(Query query, int limit, String originalQuery, boolean exactSnippet)
            throws Exception {
        try (DirectoryReader reader = DirectoryReader.open(directory)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            searcher.setSimilarity(new BM25Similarity());
            TopDocs top = searcher.search(query, limit);
            if (top.scoreDocs.length == 0) {
                return "No results (mode=smart/exact Lucene). Try another query or mode.\n"
                        + "(no results)";
            }
            List<CodeHit> hits = new ArrayList<>();
            for (ScoreDoc sd : top.scoreDocs) {
                Document doc = searcher.storedFields().document(sd.doc);
                String path = doc.get("path");
                Path file = dumpRoot.resolve(path);
                String content = BslTextFiles.readText(file);
                String snippet;
                if (exactSnippet) {
                    int idx = content.indexOf(originalQuery);
                    snippet = idx >= 0
                            ? snippetAround(content, idx, idx + originalQuery.length())
                            : snippetForSmart(content, originalQuery);
                } else {
                    snippet = snippetForSmart(content, originalQuery);
                }
                hits.add(new CodeHit(doc.get("name"), path, snippet));
            }
            return formatHits(hits, "lucene");
        }
    }

    private static String snippetForSmart(String content, String query) throws IOException {
        try (Analyzer analyzer = new StandardAnalyzer()) {
            List<String> tokens = analyzeTokens(analyzer, query);
            for (String t : tokens) {
                int idx = indexOfIgnoreCase(content, t);
                if (idx >= 0) {
                    return snippetAround(content, idx, idx + t.length());
                }
            }
        }
        return truncateOneLine(content, 160);
    }

    private static int indexOfIgnoreCase(String hay, String needle) {
        return hay.toLowerCase().indexOf(needle.toLowerCase());
    }

    private static List<String> analyzeTokens(Analyzer analyzer, String text) throws IOException {
        List<String> out = new ArrayList<>();
        try (TokenStream ts = analyzer.tokenStream("content", text)) {
            CharTermAttribute attr = ts.addAttribute(CharTermAttribute.class);
            ts.reset();
            while (ts.incrementToken()) {
                out.add(attr.toString());
            }
            ts.end();
        }
        return out;
    }

    private static String formatHits(List<CodeHit> hits, String modeLabel) {
        if (hits.isEmpty()) {
            return "No results (" + modeLabel + ").\n(no results)";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Found ").append(hits.size()).append(" module(s) [").append(modeLabel).append("]\n\n");
        int i = 1;
        for (CodeHit h : hits) {
            sb.append(i++).append(". ").append(h.name()).append("\n");
            sb.append("   path: ").append(h.path()).append("\n");
            sb.append("   fragment: ").append(h.fragment().replace("\r\n", "\n").replace("\n", " ")).append("\n\n");
        }
        return sb.toString().stripTrailing();
    }

    private static String snippetAround(String content, int start, int end) {
        int radius = 80;
        int from = Math.max(0, start - radius);
        int to = Math.min(content.length(), end + radius);
        String slice = content.substring(from, to).replace("\r\n", "\n").replace("\n", " ");
        String prefix = from > 0 ? "…" : "";
        String suffix = to < content.length() ? "…" : "";
        return prefix + slice + suffix;
    }

    private static String truncateOneLine(String s, int max) {
        String one = s.replace("\r\n", " ").replace("\n", " ").strip();
        return one.length() <= max ? one : one.substring(0, max) + "…";
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException e) {
                    log.warn("Could not delete {}", p, e);
                }
            });
        }
    }

    private record CodeHit(String name, String path, String fragment) {}
}
