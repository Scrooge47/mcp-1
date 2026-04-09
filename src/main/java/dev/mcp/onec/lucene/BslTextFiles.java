package dev.mcp.onec.lucene;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BslTextFiles {

    private BslTextFiles() {}

    public static String readText(Path path) throws IOException {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (MalformedInputException ex) {
            return Files.readString(path, Charset.defaultCharset());
        }
    }
}
