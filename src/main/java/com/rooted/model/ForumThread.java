package com.rooted.model;

/**
 * Represents a discussion thread inside a forum.
 * Maps to the `threads` table in the database.
 *
 * Named ForumThread (not Thread) to avoid conflict with java.lang.Thread.
 */
public class ForumThread extends AuthoredContent {

    private int forumId;
    private String title;

    // Computed fields — populated by DAO via JOINs, not stored in DB
    private String forumName;      // name from forums table
    private int postCount;         // COUNT of posts in this thread

    public ForumThread() {}

    public ForumThread(int forumId, int userId, String title) {
        this.forumId = forumId;
        setUserId(userId);
        this.title = title;
    }

    @Override
    public String getEntityType() {
        return "ForumThread";
    }

    @Override
    public String getSummary() {
        return title != null ? title : "";
    }

    public int getForumId() { return forumId; }
    public void setForumId(int forumId) { this.forumId = forumId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getForumName() { return forumName; }
    public void setForumName(String forumName) { this.forumName = forumName; }

    public int getPostCount() { return postCount; }
    public void setPostCount(int postCount) { this.postCount = postCount; }

    @Override
    public String toString() {
        return "ForumThread{id=" + getId() + ", title='" + title + "', forumId=" + forumId + "}";
    }
}
