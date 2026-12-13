package io.github.hdzitao.editstarters.metadata.command;

import io.github.hdzitao.editstarters.metadata.MetadataVerifier;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * 校验数据目录并输出结果。
 *
 * @version 5.0.0
 */
public final class VerifyCommand {
    private final MetadataVerifier verifier;

    public VerifyCommand(MetadataVerifier verifier) {
        this.verifier = verifier;
    }

    /**
     * @return true 表示校验通过
     */
    public boolean run(Path dataDir) throws IOException {
        List<String> errors = verifier.verify(dataDir);
        if (errors.isEmpty()) {
            System.out.println("Metadata OK: " + dataDir.toAbsolutePath());
            return true;
        }

        errors.forEach(error -> System.err.println("ERROR: " + error));
        System.err.println("Metadata verification failed: " + errors.size() + " error(s)");
        return false;
    }
}
