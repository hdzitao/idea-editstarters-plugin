package io.github.hdzitao.editstarters.metadata;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class StartSpringIoClientTest {
    @Test
    public void picksOnlyStableBootLines() {
        String json = "{\n"
                + "  \"bootVersions\": {\n"
                + "    \"content\": [\n"
                + "      {\"id\": \"4.2.0\"},\n"
                + "      {\"id\": \"4.1.3\"},\n"
                + "      {\"id\": \"4.2.1-SNAPSHOT\"},\n"
                + "      {\"id\": \"4.0.0-RC1\"}\n"
                + "    ]\n"
                + "  }\n"
                + "}";

        assertEquals(Arrays.asList("4.2", "4.1"), StartSpringIoClient.stableLines(json));
    }

    @Test
    public void returnsEmptyWhenBootVersionsMissing() {
        assertTrue(StartSpringIoClient.stableLines("{}").isEmpty());
    }
}
