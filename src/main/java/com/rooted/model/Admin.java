package com.rooted.model;

/*---Admin--- */
public class Admin extends User
{
    public Admin(int id, String username, String email, String displayName, String passwordHash)
    {
        super(id, username, email, displayName, passwordHash);
    }
}

