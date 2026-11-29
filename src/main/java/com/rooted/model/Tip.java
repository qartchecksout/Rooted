package com.rooted.model;

import java.time.LocalDateTime;

/**
 * Represents a shared gardening tip submitted by a member.
 * Maps to the `tips` table and supports optional photos and moderation status.
 */
public class Tip {

    private static final int EXCERPT_LENGTH = 180;

    private int           id;
    private int           userId;
    private String        title;
    private String        description;
    private String        photoUrl;
    private String        status;      // PENDING, APPROVED, REJECTED
    private LocalDateTime createdAt;

    // Computed field from JOIN with users
    private String        authorName;

    public Tip() {}

    public Tip(int userId, String title, String description, String photoUrl, String status) {
        this.userId = userId;
        this.title = title;
        this.description = description;
        this.photoUrl = photoUrl;
        this.status = status;
    }

    public int getId()                          { return id; }
    public void setId(int id)                   { this.id = id; }

    public int getUserId()                      { return userId; }
    public void setUserId(int userId)           { this.userId = userId; }

    public String getTitle()                    { return title; }
    public void setTitle(String title)          { this.title = title; }

    public String getDescription()              { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getPhotoUrl()                 { return photoUrl; }
    public void setPhotoUrl(String photoUrl)    { this.photoUrl = photoUrl; }

    public String getStatus()                   { return status; }
    public void setStatus(String status)        { this.status = status; }

    public LocalDateTime getCreatedAt()                 { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt)   { this.createdAt = createdAt; }

    public String getAuthorName()                       { return authorName; }
    public void setAuthorName(String authorName)        { this.authorName = authorName; }

    public String getExcerpt() {
        if (description == null || description.isEmpty()) return "";
        if (description.length() <= EXCERPT_LENGTH) return description;
        return description.substring(0, EXCERPT_LENGTH).trim() + "...";
    }
}
