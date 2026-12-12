package io.github.hdzitao.editstarters.cache;

import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.version.Versions;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class SpringBootJsonTest {
    @Test
    public void roundTrip() {
        InitializrCache.SpringBootConverter converter = new InitializrCache.SpringBootConverter();
        SpringBoot source = new SpringBoot(Versions.parse("3.1.0"), Collections.emptyList());

        SpringBoot restored = converter.fromString(converter.toString(source));

        assertNotNull(restored);
        assertEquals("3.1.0", restored.getVersion().getOriginalText());
    }
}
