package com.assignment.github.service;

import com.assignment.github.dto.GitHubSearchResponse;
import com.assignment.github.dto.RepositoryDto;
import com.assignment.github.dto.SearchRequest;
import com.assignment.github.exception.GitHubApiException;
import com.assignment.github.model.Repository;
import com.assignment.github.repository.RepositoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Core business logic: fetch from GitHub, upsert into DB, retrieve with filters.
 */
@Service
public class GitHubRepositoryServiceImpl implements GitHubRepositoryService {

    private static final Logger log = LoggerFactory.getLogger(GitHubRepositoryServiceImpl.class);

    private final GitHubApiClient gitHubApiClient;
    private final RepositoryRepository repositoryRepository;
    private final RepositoryMapper mapper;

    public GitHubRepositoryServiceImpl(
            GitHubApiClient gitHubApiClient,
            RepositoryRepository repositoryRepository,
            RepositoryMapper mapper) {
        this.gitHubApiClient = gitHubApiClient;
        this.repositoryRepository = repositoryRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public List<RepositoryDto> searchAndSave(SearchRequest request) {
        GitHubSearchResponse response = gitHubApiClient.searchRepositories(
                request.getQuery(),
                request.getLanguage(),
                request.getSort()
        );

        List<GitHubSearchResponse.GitHubRepoItem> items = response.getItems();
        if (items == null || items.isEmpty()) {
            log.info("No repositories found for query: {}", request.getQuery());
            return Collections.emptyList();
        }

        List<Repository> saved = items.stream()
                .map(this::upsert)
                .collect(Collectors.toList());

        log.info("Upserted {} repositories into the database", saved.size());

        return saved.stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RepositoryDto> getStoredRepositories(String language, Integer minStars, String sort) {
        String sortField = resolveSortField(sort);
        List<Repository> repos = repositoryRepository.findWithFilters(language, minStars, sortField);
        return repos.stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Upserts a single GitHub repository item: updates if already stored, inserts otherwise.
     */
    private Repository upsert(GitHubSearchResponse.GitHubRepoItem item) {
        Optional<Repository> existing = repositoryRepository.findByGithubId(item.getId());
        if (existing.isPresent()) {
            Repository repo = existing.get();
            mapper.updateEntity(repo, item);
            return repositoryRepository.save(repo);
        } else {
            return repositoryRepository.save(mapper.toEntity(item));
        }
    }

    /**
     * Maps API sort param (stars/forks/updated) to entity field name used in JPQL.
     */
    private String resolveSortField(String sort) {
        if (sort == null) return "starsCount";
        return switch (sort.toLowerCase()) {
            case "forks" -> "forksCount";
            case "updated" -> "lastUpdated";
            default -> "starsCount";
        };
    }
}
