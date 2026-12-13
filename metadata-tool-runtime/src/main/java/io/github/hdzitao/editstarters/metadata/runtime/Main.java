package io.github.hdzitao.editstarters.metadata.runtime;

import io.github.hdzitao.editstarters.metadata.MetadataStore;
import io.github.hdzitao.editstarters.metadata.MetadataVerifier;
import io.github.hdzitao.editstarters.metadata.StartSpringIoClient;
import io.github.hdzitao.editstarters.metadata.command.UpdateCommand;
import io.github.hdzitao.editstarters.metadata.command.VerifyCommand;
import io.github.hdzitao.editstarters.metadata.github.BackfillCommand;
import io.github.hdzitao.editstarters.metadata.github.GitHubApiClient;
import io.github.hdzitao.editstarters.metadata.github.MetadataDiscoverer;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * metadata-tool 入口，只负责参数解析和命令分发。
 *
 * <pre>
 * update   [--base-url https://start.spring.io] [--data-dir bootVersion]
 * backfill --version 3.5 [--data-dir bootVersion]
 * verify   [--data-dir bootVersion]
 * </pre>
 *
 * @version 5.0.0
 */
public final class Main {
    private static final String DEFAULT_BASE_URL = "https://start.spring.io";
    private static final String DEFAULT_DATA_DIR = "bootVersion";

    private Main() {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            usage();
            System.exit(2);
        }

        try {
            Map<String, String> options = parseOptions(args);
            Path dataDir = Paths.get(options.getOrDefault("data-dir", DEFAULT_DATA_DIR));

            switch (args[0]) {
                case "update":
                    runUpdate(options, dataDir);
                    break;
                case "backfill":
                    runBackfill(options, dataDir);
                    break;
                case "verify":
                    runVerify(dataDir);
                    break;
                default:
                    usage();
                    System.exit(2);
                    break;
            }
        } catch (IllegalArgumentException e) {
            System.err.println("ERROR: " + e.getMessage());
            usage();
            System.exit(2);
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static void runUpdate(Map<String, String> options, Path dataDir) throws Exception {
        String baseUrl = options.getOrDefault("base-url", DEFAULT_BASE_URL);
        new UpdateCommand(new StartSpringIoClient(baseUrl), new MetadataStore()).run(dataDir);
        System.out.println("Updated metadata in " + dataDir.toAbsolutePath());
    }

    private static void runBackfill(Map<String, String> options, Path dataDir) throws Exception {
        String version = required(options, "version");
        MetadataDiscoverer discoverer = new MetadataDiscoverer(new GitHubApiClient());
        new BackfillCommand(new MetadataStore(), discoverer).run(dataDir, version);
        System.out.println("Backfilled " + version + " into " + dataDir.toAbsolutePath());
    }

    private static void runVerify(Path dataDir) throws Exception {
        if (!new VerifyCommand(new MetadataVerifier()).run(dataDir)) {
            System.exit(1);
        }
    }

    private static String required(Map<String, String> options, String key) {
        String value = options.get(key);
        if (value == null || value.trim().isEmpty()) {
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
        System.err.println(
                "Usage:\n"
                        + "  metadata-tool update   [--base-url https://start.spring.io] [--data-dir bootVersion]\n"
                        + "  metadata-tool backfill --version 3.5 [--data-dir bootVersion]\n"
                        + "  metadata-tool verify   [--data-dir bootVersion]");
    }
}
