package com.rooted.model;

/**
 * Abstract base class for user-authored community content (threads, posts, journals).
 */
public abstract class AuthoredContent extends BaseEntity {

    private int userId;
    private String authorName; // Computed field populated via JOIN with users table

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    /**
     * Polymorphic summary representation of the authored item.
     */
    public abstract String getSummary();
}
