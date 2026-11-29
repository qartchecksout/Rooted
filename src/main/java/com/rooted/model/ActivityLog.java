package com.rooted.model;


import java.time.LocalDateTime;


public class ActivityLog
{
    private int id;
    private Integer userId;
    private String action;
    private String details;
    private LocalDateTime createdAt;


    public ActivityLog(int id, Integer userId, String action, String details, LocalDateTime createdAt)
    {
        this.id = id;
        this.userId = userId;
        setAction(action);
        this.details = details;

        if(createdAt == null)
            throw new IllegalArgumentException("Activity timestamp cannot be null.");

        this.createdAt = createdAt;
    }


    public int getId(){ return id;}
    public Integer getUserId(){ return userId;}
    public String getAction(){ return action;}
    public String getDetails(){ return details;}
    public LocalDateTime getCreatedAt(){ return createdAt;}


    public void setAction(String action)
    {
        if(action == null || action.isBlank())
            throw new IllegalArgumentException("Activity action cannot be empty.");
        this.action = action;
    }
}