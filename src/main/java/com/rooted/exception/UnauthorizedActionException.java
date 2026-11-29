package com.rooted.exception;

public class UnauthorizedActionException extends RootedException 
{
    public UnauthorizedActionException(String message) 
    {
        super(message);
    }
}