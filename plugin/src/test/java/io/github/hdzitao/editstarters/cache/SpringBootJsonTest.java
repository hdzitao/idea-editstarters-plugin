package io.github.hdzitao.editstarters.cache;

import io.github.hdzitao.editstarters.dependency.Bom;
import io.github.hdzitao.editstarters.springboot.Module;
import io.github.hdzitao.editstarters.springboot.SpringBoot;
import io.github.hdzitao.editstarters.springboot.Starter;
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

    @Test
    public void roundTripPreservesMultipleBoms() {
        Starter starter = new Starter();
        starter.setGroupId("org.springframework.boot");
        starter.setArtifactId("spring-boot-starter-web");
        starter.addBom(new Bom("com.example", "composite-bom", "1.0.0"));
        starter.addBom(new Bom("com.example", "base-bom", "2.0.0"));
        Module module = new Module();
        module.setName("Web");
        module.setValues(Collections.singletonList(starter));
        SpringBoot source = new SpringBoot(Versions.parse("3.1.0"), Collections.singletonList(module));

        InitializrCache.SpringBootConverter converter = new InitializrCache.SpringBootConverter();
        SpringBoot restored = converter.fromString(converter.toString(source));

        assertNotNull(restored);
        assertEquals(2, restored.getModules().get(0).getValues().get(0).getBoms().size());
        assertEquals("base-bom", restored.getModules().get(0).getValues().get(0).getBoms().get(1).getArtifactId());
    }
}
