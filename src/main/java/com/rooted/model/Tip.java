package com.rooted.model;

public class Tip 
{
    private int id;
    private String title;
    private String description;
    private int authorId;
    private String imagePath;
    private ContentStatus status;

    public Tip(int id, String title, String description, int authorId, String imagePath) 
    {

        this.id = id;
        setTitle(title);
        setDescription(description);
        this.authorId = authorId;
        this.imagePath = imagePath;
        this.status = ContentStatus.PENDING;
    }

    public int getId(){ return id;}

    public int getAuthorId(){ return authorId;}

    public String getTitle(){ return title;}
    public void setTitle(String title) 
    {
        if (title == null || title.isBlank()) 
        {
            throw new IllegalArgumentException("Tip title cannot be empty.");
        }
        this.title = title;
    }

    public String getDescription(){ return description;}
    public void setDescription(String description) 
    {
        if (description == null || description.isBlank()) 
        {
            throw new IllegalArgumentException("Tip description cannot be empty.");
        }
        this.description = description;
    }

    public String getImagePath(){ return imagePath;}
    public void setImagePath(String imagePath) 
    {
        this.imagePath = imagePath;
    }

    public ContentStatus getStatus(){ return status;}
    public void setStatus(ContentStatus status) 
    {
        if (status == null) 
        {
            throw new IllegalArgumentException("Tip status cannot be null.");
        }
        this.status = status;
    }
}