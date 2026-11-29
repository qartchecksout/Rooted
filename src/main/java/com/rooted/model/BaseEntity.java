package com.rooted.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Abstract base class for persisted domain models in Rooted.
 * Provides shared identity, creation timestamp, and polymorphic entity-type metadata.
 */
public abstract class BaseEntity implements Identifiable {

    private int id;
    private LocalDateTime createdAt;

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Returns a human-readable domain entity type label.
     */
    public abstract String getEntityType();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BaseEntity that = (BaseEntity) o;
        return id > 0 && id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }
}
