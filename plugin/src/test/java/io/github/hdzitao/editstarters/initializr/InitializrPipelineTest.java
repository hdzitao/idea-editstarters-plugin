package io.github.hdzitao.editstarters.initializr;

import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.*;

public class InitializrPipelineTest {
    private final InitializrResult result = new InitializrResult(
            new SpringBoot(Versions.parse("3.1.0"), Collections.emptyList()), "test", false, 0L);

    @Test
    public void continuesAfterSourceFailure() throws Exception {
        Initializr failing = request -> {
            throw new InitializrException("first failed");
        };
        Initializr success = request -> result;

        assertSame(result, new InitializrPipeline(failing, success).initialize(new InitializrRequest()));
    }

    @Test
    public void throwsAggregatedWhenAllSourcesFail() {
        Initializr first = request -> {
            throw new InitializrException("first failed");
        };
        Initializr second = request -> {
            throw new RuntimeException("second failed");
        };

        InitializrException exception = assertThrows(InitializrException.class,
                () -> new InitializrPipeline(first, second).initialize(new InitializrRequest()));

        assertTrue(exception.getMessage().contains("first failed"));
        assertTrue(exception.getMessage().contains("second failed"));
    }
}
