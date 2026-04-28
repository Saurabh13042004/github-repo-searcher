package com.assignment.github.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * Wrapper for GitHub Search API response.
 */
@Data
public class GitHubSearchResponse {

    @JsonProperty("total_count")
    private Integer totalCount;

    @JsonProperty("incomplete_results")
    private Boolean incompleteResults;

    @JsonProperty("items")
    private List<GitHubRepoItem> items;

    @Data
    public static class GitHubRepoItem {

        @JsonProperty("id")
        private Long id;

        @JsonProperty("name")
        private String name;

        @JsonProperty("description")
        private String description;

        @JsonProperty("owner")
        private GitHubOwner owner;

        @JsonProperty("language")
        private String language;

        @JsonProperty("stargazers_count")
        private Integer stargazersCount;

        @JsonProperty("forks_count")
        private Integer forksCount;

        @JsonProperty("updated_at")
        private String updatedAt;

        @JsonProperty("html_url")
        private String htmlUrl;

        @JsonProperty("open_issues_count")
        private Integer openIssuesCount;

        @JsonProperty("watchers_count")
        private Integer watchersCount;

        @JsonProperty("default_branch")
        private String defaultBranch;
    }

    @Data
    public static class GitHubOwner {

        @JsonProperty("login")
        private String login;
    }
}
