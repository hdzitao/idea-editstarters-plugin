package io.github.hdzitao.editstarters.ui;

import io.github.hdzitao.editstarters.springboot.Link;
import io.github.hdzitao.editstarters.springboot.Starter;
import org.apache.commons.lang3.StringUtils;

/**
 * starter 展示文本
 *
 * @version 5.0.0
 */
public final class StarterFormatter {
    private StarterFormatter() {
    }

    public static String point(Starter starter) {
        return StringUtils.defaultString(starter.getGroupId())
                + " > " + StringUtils.defaultString(starter.getArtifactId());
    }

    /**
     * 详情面板使用的 HTML，超链接可直接点击
     */
    public static String descriptionHtml(Starter starter) {
        StringBuilder html = new StringBuilder("<html><body>");
        html.append("<b>").append(escape(starter.getName())).append("</b>");

        if (StringUtils.isNotBlank(starter.getDescription())) {
            html.append("<br><br>").append(escapeLines(starter.getDescription()));
        }

        if (!starter.getLinks().isEmpty()) {
            html.append("<br><br>");
            for (Link link : starter.getLinks()) {
                html.append("<a href=\"").append(escapeAttribute(link.getHref())).append("\">")
                        .append(escape(linkLabel(link))).append("</a><br>");
            }
        }

        return html.append("</body></html>").toString();
    }

    private static String linkLabel(Link link) {
        if (StringUtils.isNotBlank(link.getTitle())) {
            return link.getTitle();
        }
        if (StringUtils.isNotBlank(link.getDescription())) {
            return link.getDescription();
        }
        if ("guide".equalsIgnoreCase(link.getRel())) {
            return "Guide";
        }
        if ("reference".equalsIgnoreCase(link.getRel())) {
            return "Reference";
        }
        return StringUtils.defaultIfBlank(link.getRel(), "Link");
    }

    private static String escape(String text) {
        return StringUtils.defaultString(text)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static String escapeAttribute(String text) {
        return escape(text).replace("\"", "&quot;");
    }

    private static String escapeLines(String text) {
        return escape(text)
                .replace("\r\n", "<br>")
                .replace("\n", "<br>");
    }
}
