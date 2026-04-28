package com.assignment.github.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "repositories")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Repository {

    @Id
    @Column(name = "github_id", unique = true, nullable = false)
    private Long githubId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "owner_name", nullable = false)
    private String ownerName;

    @Column(name = "language")
    private String language;

    @Column(name = "stars_count")
    private Integer starsCount;

    @Column(name = "forks_count")
    private Integer forksCount;

    @Column(name = "last_updated")
    private Instant lastUpdated;

    @Column(name = "html_url")
    private String htmlUrl;

    @Column(name = "open_issues_count")
    private Integer openIssuesCount;

    @Column(name = "watchers_count")
    private Integer watchersCount;

    @Column(name = "default_branch")
    private String defaultBranch;
}
