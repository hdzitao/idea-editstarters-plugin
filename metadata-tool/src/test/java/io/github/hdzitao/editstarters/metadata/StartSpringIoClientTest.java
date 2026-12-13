package io.github.hdzitao.editstarters.metadata;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class StartSpringIoClientTest {
    @Test
    public void picksOnlyStableBootLines() {
        String json = """
                {
                  "bootVersions": {
                    "content": [
                      {"id": "4.2.0"},
                      {"id": "4.1.3"},
                      {"id": "4.2.1-SNAPSHOT"},
                      {"id": "4.0.0-RC1"}
                    ]
                  }
                }
                """;

        assertEquals(List.of("4.2", "4.1"), StartSpringIoClient.stableLines(json));
    }

    @Test
    public void returnsEmptyWhenBootVersionsMissing() {
        assertTrue(StartSpringIoClient.stableLines("{}").isEmpty());
    }
}
