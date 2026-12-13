package io.github.hdzitao.editstarters.metadata;

import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * metadata 数据目录读写。
 *
 * @version 5.0.0
 */
public final class MetadataStore {
    public static final String MAP_FILE = "metadata_map.json";

    public MetadataMap readMap(Path dataDir) throws IOException {
        return MetadataMap.read(dataDir.resolve(MAP_FILE));
    }

    public void writeMap(Path dataDir, MetadataMap map) throws IOException {
        map.write(dataDir.resolve(MAP_FILE));
    }

    /**
     * 格式化 JSON 并写入；内容不变时不改动文件
     */
    public Path writeJson(Path dataDir, String fileName, String json) throws IOException {
        Path file = dataDir.resolve(fileName);
        writeIfChanged(file, pretty(json));
        return file;
    }

    public String readText(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    static void writeIfChanged(Path file, String content) throws IOException {
        if (Files.isRegularFile(file) && normalize(readAll(file)).equals(normalize(content))) {
            return;
        }
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
    }

    static String pretty(String json) {
        return MetadataMap.gson().toJson(JsonParser.parseString(json)) + "\n";
    }

    public static String sha256(Path file) throws IOException {
        String content = normalize(readAll(file));
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte b : digest.digest()) {
                result.append(String.format("%02x", b));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String normalize(String value) {
        return value.replace("\r\n", "\n");
    }

    private static String readAll(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }
}
