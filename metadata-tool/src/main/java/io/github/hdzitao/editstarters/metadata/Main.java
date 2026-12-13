package io.github.hdzitao.editstarters.metadata;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * metadata-tool 入口
 *
 * <pre>
 * update   [--base-url https://start.spring.io] [--data-dir bootVersion]
 * backfill --version 3.5 --yaml &lt;url-or-file&gt; [--data-dir bootVersion]
 * verify   [--data-dir bootVersion]
 * </pre>
 *
 * @version 5.0.0
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            usage();
            System.exit(2);
        }

        Map<String, String> options = parseOptions(args);
        Path dataDir = Path.of(options.getOrDefault("data-dir", "bootVersion"));

        try {
            switch (args[0]) {
                case "update" -> {
                    String baseUrl = options.getOrDefault("base-url", "https://start.spring.io");
                    new Indexer().update(dataDir, baseUrl);
                    System.out.println("Updated metadata in " + dataDir.toAbsolutePath());
                }
                case "backfill" -> {
                    String version = required(options, "version");
                    String yaml = readYaml(required(options, "yaml"));
                    new Indexer().backfill(dataDir, version, yaml);
                    System.out.println("Backfilled " + version + " into " + dataDir.toAbsolutePath());
                }
                case "verify" -> {
                    List<String> errors = new Indexer().verify(dataDir);
                    if (!errors.isEmpty()) {
                        errors.forEach(error -> System.err.println("ERROR: " + error));
                        System.err.println("Metadata verification failed: " + errors.size() + " error(s)");
                        System.exit(1);
                    }
                    System.out.println("Metadata OK: " + dataDir.toAbsolutePath());
                }
                default -> {
                    usage();
                    System.exit(2);
                }
            }
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static String readYaml(String location) throws Exception {
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return new HttpFetcher().get(location);
        }
        return Files.readString(Path.of(location), StandardCharsets.UTF_8);
    }

    private static String required(Map<String, String> options, String key) {
        String value = options.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing --" + key);
        }
        return value;
    }

    private static Map<String, String> parseOptions(String[] args) {
        Map<String, String> options = new HashMap<>();
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                throw new IllegalArgumentException("Unexpected argument: " + arg);
            }
            String key = arg.substring(2);
            String value = i + 1 < args.length && !args[i + 1].startsWith("--") ? args[++i] : "";
            options.put(key, value);
        }
        return options;
    }

    private static void usage() {
        System.err.println("""
                Usage:
                  metadata-tool update   [--base-url https://start.spring.io] [--data-dir bootVersion]
                  metadata-tool backfill --version 3.5 --yaml <url-or-file> [--data-dir bootVersion]
                  metadata-tool verify   [--data-dir bootVersion]
                """);
    }
}
