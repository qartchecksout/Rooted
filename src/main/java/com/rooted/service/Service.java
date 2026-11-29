package com.rooted.service;

/**
 * Common service contract for Rooted application services.
 */
public interface Service {

    /**
     * Returns the logical name of this service component.
     */
    default String getServiceName() {
        return getClass().getSimpleName();
    }
}
