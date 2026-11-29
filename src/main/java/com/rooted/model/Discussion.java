package com.rooted.model;

public class Discussion 
{

    private int id;
    private String title;
    private String description;
    private int authorId;
    private ContentStatus status;

    public Discussion(int id, String title, String description, int authorId)
    {
        this.id = id;
        setTitle(title);
        setDescription(description);
        this.authorId = authorId;
        this.status = ContentStatus.PENDING;
    }

    public int getId(){ return id;}
    public int getAuthorId(){ return authorId;}

    public String getTitle(){ return title;}
    public void setTitle(String title) 
    {
        if (title == null || title.isBlank()) 
        {
            throw new IllegalArgumentException("Discussion title cannot be empty.");
        }
        this.title = title;
    }

    public String getDescription(){ return description;}
    public void setDescription(String description) 
    {
        if (description == null || description.isBlank()) 
        {
            throw new IllegalArgumentException("Discussion content cannot be empty.");
        }
        this.description = description;
    }

    public ContentStatus getStatus(){ return status;}
    public void setStatus(ContentStatus status) 
    {
        if (status == null) 
        {
            throw new IllegalArgumentException("Discussion status cannot be null.");
        }
        this.status = status;
    }
}