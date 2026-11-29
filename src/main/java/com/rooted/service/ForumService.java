package com.rooted.service;

import com.rooted.model.Forum;
import com.rooted.model.ForumThread;
import com.rooted.model.Post;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for discussion boards, threads, and replies.
 */
public interface ForumService extends Service {

    List<Forum> getAllForums();

    Optional<Forum> getForumById(int id);

    Optional<Forum> getForumBySlug(String slug);

    List<ForumThread> getRecentThreads(int limit);

    List<ForumThread> getThreadsByForumId(int forumId);

    Optional<ForumThread> getThreadById(int threadId);

    List<Post> getPostsByThreadId(int threadId);

    /**
     * Atomically creates a new discussion thread and its initial post within one JDBC transaction.
     */
    ForumThread createThreadWithInitialPost(int forumId, int userId, String title, String body);

    /**
     * Appends a reply post to an existing discussion thread.
     */
    Post addReply(int threadId, int userId, String body);
}
