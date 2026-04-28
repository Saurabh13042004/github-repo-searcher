package com.assignment.github.service;

import com.assignment.github.dto.GitHubSearchResponse;
import com.assignment.github.dto.RepositoryDto;
import com.assignment.github.model.Repository;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Maps between GitHub API response, JPA entity, and DTO.
 */
@Component
public class RepositoryMapper {

    public Repository toEntity(GitHubSearchResponse.GitHubRepoItem item) {
        return Repository.builder()
                .githubId(item.getId())
                .name(item.getName())
                .description(item.getDescription())
                .ownerName(item.getOwner() != null ? item.getOwner().getLogin() : null)
                .language(item.getLanguage())
                .starsCount(item.getStargazersCount())
                .forksCount(item.getForksCount())
                .lastUpdated(item.getUpdatedAt() != null ? Instant.parse(item.getUpdatedAt()) : null)
                .htmlUrl(item.getHtmlUrl())
                .openIssuesCount(item.getOpenIssuesCount())
                .watchersCount(item.getWatchersCount())
                .defaultBranch(item.getDefaultBranch())
                .build();
    }

    public void updateEntity(Repository existing, GitHubSearchResponse.GitHubRepoItem item) {
        existing.setName(item.getName());
        existing.setDescription(item.getDescription());
        existing.setOwnerName(item.getOwner() != null ? item.getOwner().getLogin() : null);
        existing.setLanguage(item.getLanguage());
        existing.setStarsCount(item.getStargazersCount());
        existing.setForksCount(item.getForksCount());
        existing.setLastUpdated(item.getUpdatedAt() != null ? Instant.parse(item.getUpdatedAt()) : null);
        existing.setHtmlUrl(item.getHtmlUrl());
        existing.setOpenIssuesCount(item.getOpenIssuesCount());
        existing.setWatchersCount(item.getWatchersCount());
        existing.setDefaultBranch(item.getDefaultBranch());
    }

    public RepositoryDto toDto(Repository repo) {
        return RepositoryDto.builder()
                .id(repo.getGithubId())
                .name(repo.getName())
                .description(repo.getDescription())
                .owner(repo.getOwnerName())
                .language(repo.getLanguage())
                .stars(repo.getStarsCount())
                .forks(repo.getForksCount())
                .lastUpdated(repo.getLastUpdated())
                .htmlUrl(repo.getHtmlUrl())
                .openIssues(repo.getOpenIssuesCount())
                .watchers(repo.getWatchersCount())
                .defaultBranch(repo.getDefaultBranch())
                .build();
    }
}
