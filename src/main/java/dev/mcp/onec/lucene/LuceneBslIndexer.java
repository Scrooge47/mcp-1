package dev.mcp.onec.lucene;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LuceneBslIndexer {

    private static final Logger log = LoggerFactory.getLogger(LuceneBslIndexer.class);

    private LuceneBslIndexer() {}

    public static void build(Path dumpRoot, Path indexDir) throws IOException {
        Files.createDirectories(indexDir);
        try (Directory dir = FSDirectory.open(indexDir);
                IndexWriter writer = new IndexWriter(dir, new IndexWriterConfig(new StandardAnalyzer()))) {
            Files.walkFileTree(dumpRoot, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    if (file.getFileName().toString().endsWith(".bsl")) {
                        indexOneFile(writer, dumpRoot, file);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
            writer.commit();
        }
        log.info("Lucene index built at {} from dump {}", indexDir, dumpRoot);
    }

    private static void indexOneFile(IndexWriter writer, Path dumpRoot, Path file) throws IOException {
        String content = BslTextFiles.readText(file);
        String rel = BslDocumentPaths.relativePath(dumpRoot, file);
        Document doc = new Document();
        doc.add(new StringField("path", rel, Field.Store.YES));
        doc.add(new StoredField("name", BslDocumentPaths.logicalName(dumpRoot, file)));
        doc.add(new StoredField("category", BslDocumentPaths.category(dumpRoot, file)));
        doc.add(new StoredField(
                "moduleType",
                BslDocumentPaths.moduleType(file.getFileName().toString())));
        doc.add(new TextField("content", content, Field.Store.NO));
        writer.addDocument(doc);
    }
}
