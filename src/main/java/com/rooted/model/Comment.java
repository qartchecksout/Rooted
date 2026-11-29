package com.rooted.model;


public class Comment 
{
    private int id;
    private int discussionId;
    private int authorId;
    private String content;


    public Comment(int id, int discussionId, int authorId, String content) 
    {
        this.id = id;
        this.discussionId = discussionId;
        this.authorId = authorId;
        setContent(content);
    }


    public int getId(){ return id;}
    public int getDiscussionId(){ return discussionId;}
    public int getAuthorId(){ return authorId;}


    public String getContent(){ return content;}
    public void setContent(String content) 
    {
        if (content == null || content.isBlank()) 
        {
            throw new IllegalArgumentException("Comment cannot be empty.");
        }
        this.content = content;
    }
}