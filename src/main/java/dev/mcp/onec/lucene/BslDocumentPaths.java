package dev.mcp.onec.lucene;

import java.nio.file.Path;

/**
 * Derives display fields from a path inside a DumpConfigToFiles tree.
 */
public final class BslDocumentPaths {

    private BslDocumentPaths() {}

    public static String relativePath(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    public static String category(Path root, Path file) {
        Path rel = root.relativize(file);
        if (rel.getNameCount() >= 1) {
            return rel.getName(0).toString();
        }
        return "";
    }

    public static String moduleType(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }

    /**
     * Human-readable name: parent folder + module file stem when possible.
     */
    public static String logicalName(Path root, Path file) {
        Path rel = root.relativize(file);
        String stem = moduleType(file.getFileName().toString());
        if (rel.getNameCount() >= 2) {
            String parent = rel.getName(rel.getNameCount() - 2).toString();
            return parent + "." + stem;
        }
        return stem;
    }
}
