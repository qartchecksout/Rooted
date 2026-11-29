package com.rooted.model;

/**
 * Common contract for domain entities identified by an integer primary key.
 */
public interface Identifiable {

    int getId();

    void setId(int id);
}
