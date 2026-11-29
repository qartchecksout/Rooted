package com.rooted.model;

/**
 * Represents an individual reply inside a forum thread.
 * Maps to the `posts` table in the database.
 */
public class Post extends AuthoredContent {

    private static final int SUMMARY_LENGTH = 160;

    private int threadId;
    private String body;

    public Post() {}

    /** Constructor used when creating a new post (before DB insert). */
    public Post(int threadId, int userId, String body) {
        this.threadId = threadId;
        setUserId(userId);
        this.body = body;
    }

    @Override
    public String getEntityType() {
        return "Post";
    }

    @Override
    public String getSummary() {
        if (body == null || body.isEmpty()) return "";
        if (body.length() <= SUMMARY_LENGTH) return body;
        return body.substring(0, SUMMARY_LENGTH).trim() + "...";
    }

    public int getThreadId() { return threadId; }
    public void setThreadId(int threadId) { this.threadId = threadId; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    @Override
    public String toString() {
        return "Post{id=" + getId() + ", threadId=" + threadId + ", author='" + getAuthorName() + "'}";
    }
}
