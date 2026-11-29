package com.rooted.service;

import com.rooted.model.Journal;

import java.util.List;

/**
 * Service interface for personal garden journal management.
 */
public interface JournalService extends ReadService<Journal> {

    List<Journal> getRecentJournals(int limit);

    List<Journal> getJournalsByUserId(int userId);

    Journal createJournal(int userId, String title, String body);
}
