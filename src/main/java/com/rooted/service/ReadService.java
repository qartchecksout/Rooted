package com.rooted.service;

import java.util.Optional;

/**
 * Generic read-lookup contract extending {@link Service}.
 *
 * @param <T> domain entity type
 */
public interface ReadService<T> extends Service {

    Optional<T> findById(int id);
}
