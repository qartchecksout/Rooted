package com.rooted.model;

/**
 * Represents a personal garden journal entry written by a member.
 * Maps to the `journals` table in the database.
 */
public class Journal extends AuthoredContent {

    private static final int EXCERPT_LENGTH = 200;

    private String title;
    private String body;

    public Journal() {}

    /** Constructor used when creating a new journal entry (before DB insert). */
    public Journal(int userId, String title, String body) {
        setUserId(userId);
        this.title = title;
        this.body = body;
    }

    @Override
    public String getEntityType() {
        return "Journal";
    }

    @Override
    public String getSummary() {
        return getExcerpt();
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    /**
     * Returns a short preview of the journal body for listing pages.
     * Trims to EXCERPT_LENGTH characters and appends "..." if truncated.
     * Safe to call even if body is null.
     *
     * @return excerpt string, never null
     */
    public String getExcerpt() {
        if (body == null || body.isEmpty()) return "";
        if (body.length() <= EXCERPT_LENGTH) return body;
        return body.substring(0, EXCERPT_LENGTH).trim() + "...";
    }

    @Override
    public String toString() {
        return "Journal{id=" + getId() + ", title='" + title + "', author='" + getAuthorName() + "'}";
    }
}
