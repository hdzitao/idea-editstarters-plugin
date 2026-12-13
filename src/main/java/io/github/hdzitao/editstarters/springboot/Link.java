package io.github.hdzitao.editstarters.springboot;

/**
 * starter 相关链接（guide / reference）
 *
 * @version 5.0.0
 */
public class Link {
    private String rel;
    private String href;
    private String title;
    private String description;

    public Link() {
    }

    public Link(String rel, String href, String title, String description) {
        this.rel = rel;
        this.href = href;
        this.title = title;
        this.description = description;
    }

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
