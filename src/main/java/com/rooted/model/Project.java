package com.rooted.model;


public class Project 
{
    private int id;
    private String title;
    private String description;
    private int progress;
    private int ownerId;


    public Project(int id, String title, String description, int progress, int ownerId) 
    {
        this.id = id;
        setTitle(title);
        setDescription(description);
        setProgress(progress);
        this.ownerId = ownerId;
    }


    public int getId(){ return id;}
    public int getOwnerId(){ return ownerId;}


    public String getTitle(){ return title;}
    public void setTitle(String title) 
    {
        if(title == null || title.isBlank())
            throw new IllegalArgumentException("Project title cannot be empty.");

        this.title = title;
    }


    public String getDescription(){ return description;}

    public void setDescription(String description)
    {
        if(description == null || description.isBlank())
            throw new IllegalArgumentException("Project description cannot be empty.");

        this.description = description;
    }


    public int getProgress(){ return progress;}
    public void setProgress(int progress) 
    {
        if(progress < 0 || progress > 100)
            throw new IllegalArgumentException("Progress must be between 0 and 100.");

        this.progress = progress;
    }
}