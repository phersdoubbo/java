package com.example.taskboard.service;

/**
 * Small collaborator interface — used to demo {@code @Primary} vs {@code @Qualifier}
 * when more than one bean implements the same type.
 */
public interface TaskTitleNormalizer {

    String normalize(String title);
}
