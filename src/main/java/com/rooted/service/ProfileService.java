package com.rooted.service;

import com.rooted.model.ForumThread;
import com.rooted.model.Journal;
import com.rooted.model.User;

import java.util.List;

/**
 * Service interface for member directory lookups and profile updates.
 */
public interface ProfileService extends ReadService<User> {

    List<User> getAllMembers();

    List<ForumThread> getMemberThreads(int userId);

    List<Journal> getMemberJournals(int userId);

    void updateBio(int userId, String bio);

    void updateProfile(int userId, String bio, String preferences);
}
