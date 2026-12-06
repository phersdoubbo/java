package com.example.taskboard.domain;

/**
 * Interface = contract only (what), no "how".
 * Classes that implement it must provide these methods.
 */
public interface Identifiable {
    long getId();
}
