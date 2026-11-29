package com.rooted.model;

/**
 * Represents a top-level discussion board (e.g. "The Potting Shed").
 * Maps to the `forums` table in the database.
 *
 * threadCount is a computed field populated by ForumDAO via a COUNT query —
 * it is NOT a column in the forums table.
 */
public class Forum extends BaseEntity {

    private String name;
    private String slug;            // URL-friendly name e.g. "potting-shed"
    private String description;

    // Computed field — populated by DAO via JOIN/COUNT, not stored in DB
    private int threadCount;

    public Forum() {}

    public Forum(String name, String slug, String description) {
        this.name = name;
        this.slug = slug;
        this.description = description;
    }

    @Override
    public String getEntityType() {
        return "Forum";
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getThreadCount() { return threadCount; }
    public void setThreadCount(int count) { this.threadCount = count; }

    @Override
    public String toString() {
        return "Forum{id=" + getId() + ", name='" + name + "', slug='" + slug + "'}";
    }
}
