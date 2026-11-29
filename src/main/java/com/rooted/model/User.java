package com.rooted.model;


/*---User---*/
public class User 
{

    private int id;
    private String username;
    private String email;
    private String displayName;
    private String passwordHash;


    //the constructor
    public User(int id, String username, String email, String displayName, String passwordHash)
    {
        this.id = id;
        setUsername(username);
        setEmail(email);
        setDisplayName(displayName);

        if(passwordHash == null || passwordHash.isBlank())
            throw new IllegalArgumentException("Password hash cannot be empty.");

        this.passwordHash = passwordHash;
    }


    //getters and setters
    //id and passwordHash don't have public setters

    public int getId() { return id;}


    public String getUsername(){ return username;}
    public void setUsername(String username) 
    {
        if(username == null || username.isBlank())
            throw new IllegalArgumentException("Username cannot be empty.");

        this.username = username;
    }


    public String getDisplayName() { return displayName;}
    public void setDisplayName(String displayName) 
    {
        if(displayName == null || displayName.isBlank())
            throw new IllegalArgumentException("Display name cannot be empty.");

        this.displayName = displayName;
    }


    public String getEmail(){ return email;}
    public void setEmail(String email) 
    { 
        if(email == null || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"))
            throw new IllegalArgumentException("Invalid email address.");

        this.email = email; 
    }

    public String getPasswordHash(){ return passwordHash;}
}