package com.rooted.model;

import java.time.LocalDateTime;

/**
 * Represents a personal gardening project tracked by a member.
 * Maps to the `projects` table.
 */
public class Project {

    private int           id;
    private int           userId;
    private String        title;
    private String        description;
    private int           progressPercent;
    private String        status;      // Planning, In Progress, Completed
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Computed field
    private String        authorName;

    public Project() {}

    public Project(int userId, String title, String description, int progressPercent, String status) {
        this.userId = userId;
        this.title = title;
        this.description = description;
        this.progressPercent = progressPercent;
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

    public int getProgressPercent()             { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }

    public String getStatus()                   { return status; }
    public void setStatus(String status)        { this.status = status; }

    public LocalDateTime getCreatedAt()                 { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt)   { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt()                 { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt)   { this.updatedAt = updatedAt; }

    public String getAuthorName()                       { return authorName; }
    public void setAuthorName(String authorName)        { this.authorName = authorName; }
}
