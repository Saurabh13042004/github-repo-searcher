package com.assignment.github.service;

import com.assignment.github.dto.RepositoryDto;
import com.assignment.github.dto.SearchRequest;

import java.util.List;

/**
 * Service contract for GitHub repository operations.
 */
public interface GitHubRepositoryService {

    /**
     * Search GitHub for repositories matching the given criteria,
     * persist results using upsert, and return them.
     *
     * @param request search parameters
     * @return list of repository DTOs fetched and saved
     */
    List<RepositoryDto> searchAndSave(SearchRequest request);

    /**
     * Retrieve stored repositories from the local database with optional filters.
     *
     * @param language optional language filter
     * @param minStars optional minimum stars filter
     * @param sort     sort field: stars, forks, or updated
     * @return list of matching repository DTOs
     */
    List<RepositoryDto> getStoredRepositories(String language, Integer minStars, String sort);
}
