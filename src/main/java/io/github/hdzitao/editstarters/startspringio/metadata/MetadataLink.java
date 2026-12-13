package io.github.hdzitao.editstarters.startspringio.metadata;

/**
 * dependencies.content.content.links
 *
 * @version 5.0.0
 */
public class MetadataLink {
    private String rel;
    private String href;
    private boolean templated;
    private String title;
    private String description;

    public String getRel() {
        return rel;
    }

    public void setRel(String rel) {
        this.rel = rel;
    }

    public String getHref() {
        return href;
    }

    public void setHref(String href) {
        this.href = href;
    }

    public boolean isTemplated() {
        return templated;
    }

    public void setTemplated(boolean templated) {
        this.templated = templated;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
