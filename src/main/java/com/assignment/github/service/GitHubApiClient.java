package com.assignment.github.service;

import com.assignment.github.dto.GitHubSearchResponse;
import com.assignment.github.exception.GitHubApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Handles all communication with the GitHub Search REST API.
 */
@Service
public class GitHubApiClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubApiClient.class);

    private final RestTemplate restTemplate;
    private final String searchUrl;
    private final String githubToken;

    public GitHubApiClient(
            RestTemplate restTemplate,
            @Value("${github.api.search-url}") String searchUrl,
            @Value("${github.api.token:}") String githubToken) {
        this.restTemplate = restTemplate;
        this.searchUrl = searchUrl;
        this.githubToken = githubToken;
    }

    /**
     * Calls the GitHub Search API and returns parsed results.
     *
     * @param query    the search query string
     * @param language optional language filter
     * @param sort     sort field: stars, forks, or updated
     * @return parsed GitHub search response
     */
    public GitHubSearchResponse searchRepositories(String query, String language, String sort) {
        String q = buildQueryString(query, language);

        String url = UriComponentsBuilder.fromHttpUrl(searchUrl)
                .queryParam("q", q)
                .queryParam("sort", sort)
                .queryParam("order", "desc")
                .queryParam("per_page", 30)
                .toUriString();

        log.info("Calling GitHub API: {}", url);

        try {
            ResponseEntity<GitHubSearchResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    new HttpEntity<>(buildHeaders()),
                    GitHubSearchResponse.class
            );

            GitHubSearchResponse body = response.getBody();
            if (body == null || body.getItems() == null) {
                log.warn("GitHub API returned null or empty response body.");
                throw new GitHubApiException("Empty response from GitHub API");
            }

            log.info("GitHub API returned {} repositories", body.getItems().size());
            return body;

        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.FORBIDDEN || e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
                log.error("GitHub API rate limit exceeded: {}", e.getMessage());
                throw new GitHubApiException("GitHub API rate limit exceeded. Please add a token or retry later.");
            }
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                throw new GitHubApiException("GitHub API authentication failed. Check your token.");
            }
            log.error("GitHub API client error: {} {}", e.getStatusCode(), e.getMessage());
            throw new GitHubApiException("GitHub API error: " + e.getMessage());
        } catch (GitHubApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error calling GitHub API: {}", e.getMessage(), e);
            throw new GitHubApiException("Unexpected error contacting GitHub API: " + e.getMessage());
        }
    }

    private String buildQueryString(String query, String language) {
        StringBuilder q = new StringBuilder(query.trim());
        if (language != null && !language.isBlank()) {
            q.append("+language:").append(language.trim());
        }
        return q.toString();
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        if (githubToken != null && !githubToken.isBlank()) {
            headers.set("Authorization", "Bearer " + githubToken);
        }
        return headers;
    }
}
