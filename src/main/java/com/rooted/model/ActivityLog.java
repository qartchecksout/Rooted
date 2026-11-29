package com.rooted.model;

import java.time.LocalDateTime;

/**
 * Represents an activity entry for admin monitoring.
 * Maps to the `activity_logs` table.
 */
public class ActivityLog {

    private int           id;
    private Integer       userId;
    private String        username;
    private String        action;
    private String        details;
    private LocalDateTime createdAt;

    public ActivityLog() {}

    public int getId()                          { return id; }
    public void setId(int id)                   { this.id = id; }

    public Integer getUserId()                  { return userId; }
    public void setUserId(Integer userId)       { this.userId = userId; }

    public String getUsername()                 { return username; }
    public void setUsername(String username)    { this.username = username; }

    public String getAction()                   { return action; }
    public void setAction(String action)        { this.action = action; }

    public String getDetails()                  { return details; }
    public void setDetails(String details)      { this.details = details; }

    public LocalDateTime getCreatedAt()                 { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt)   { this.createdAt = createdAt; }
}
