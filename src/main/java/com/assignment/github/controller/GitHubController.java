package com.assignment.github.controller;

import com.assignment.github.dto.RepositoryDto;
import com.assignment.github.dto.RepositoryListResponse;
import com.assignment.github.dto.SearchRequest;
import com.assignment.github.dto.SearchResponse;
import com.assignment.github.service.GitHubRepositoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/github")
@Validated
@Tag(name = "GitHub Repositories", description = "Search GitHub repositories and retrieve stored results")
public class GitHubController {

    private final GitHubRepositoryService service;

    public GitHubController(GitHubRepositoryService service) {
        this.service = service;
    }

    @Operation(summary = "Search GitHub repositories", description = "Fetches repositories from the GitHub API based on search criteria and stores them in the database (upsert).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Repositories fetched and saved successfully",
                content = @Content(schema = @Schema(implementation = SearchResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
        @ApiResponse(responseCode = "502", description = "GitHub API error or rate limit exceeded", content = @Content)
    })
    @PostMapping("/search")
    public ResponseEntity<SearchResponse> searchRepositories(@Valid @RequestBody SearchRequest request) {
        List<RepositoryDto> repos = service.searchAndSave(request);
        String message = repos.isEmpty()
                ? "No repositories found for the given criteria"
                : "Repositories fetched and saved successfully";
        return ResponseEntity.ok(new SearchResponse(message, repos));
    }

    @Operation(summary = "Retrieve stored repositories", description = "Returns repositories stored in the database with optional filtering by language and minimum stars, sorted by the chosen field.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "List of matching repositories",
                content = @Content(schema = @Schema(implementation = RepositoryListResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid query parameters", content = @Content)
    })
    @GetMapping("/repositories")
    public ResponseEntity<RepositoryListResponse> getRepositories(
            @Parameter(description = "Filter by programming language (e.g. Java, Python)")
            @RequestParam(required = false) String language,

            @Parameter(description = "Minimum number of stars")
            @RequestParam(required = false) @Min(value = 0, message = "minStars must be >= 0") Integer minStars,

            @Parameter(description = "Sort field: stars (default), forks, or updated")
            @RequestParam(required = false, defaultValue = "stars")
            @Pattern(regexp = "stars|forks|updated", message = "sort must be one of: stars, forks, updated")
            String sort
    ) {
        List<RepositoryDto> repos = service.getStoredRepositories(language, minStars, sort);
        return ResponseEntity.ok(new RepositoryListResponse(repos));
    }
}
