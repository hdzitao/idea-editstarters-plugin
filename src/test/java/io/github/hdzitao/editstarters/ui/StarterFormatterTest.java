package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Link;
import io.github.hdzitao.editstarters.springboot.Starter;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StarterFormatterTest {
    @Test
    public void rendersLinksAsClickableHtml() {
        Starter starter = new Starter();
        starter.setName("Spring Web");
        starter.setDescription("Build web apps <fast> & easy");
        starter.addLink(new Link("guide", "https://spring.io/guides/gs/rest-service/",
                null, "Building a RESTful Web Service"));
        starter.addLink(new Link("reference",
                "https://docs.spring.io/spring-boot/3.1.0/reference/web.html", null, null));

        String html = StarterFormatter.descriptionHtml(starter);

        assertTrue(html.contains("<b>Spring Web</b>"));
        assertTrue(html.contains("Build web apps &lt;fast&gt; &amp; easy"));
        assertTrue(html.contains(
                "<a href=\"https://spring.io/guides/gs/rest-service/\">Building a RESTful Web Service</a>"));
        assertTrue(html.contains(">Reference</a>"));
        assertFalse(html.contains("<fast>"));
    }

    @Test
    public void fallsBackToRelWhenLinkHasNoText() {
        Starter starter = new Starter();
        starter.setName("Validation");
        starter.addLink(new Link("other", "https://example.com", null, null));

        String html = StarterFormatter.descriptionHtml(starter);

        assertTrue(html.contains("<a href=\"https://example.com\">other</a>"));
    }
}
