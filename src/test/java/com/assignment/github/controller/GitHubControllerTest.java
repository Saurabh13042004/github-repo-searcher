package com.assignment.github.controller;

import com.assignment.github.dto.RepositoryDto;
import com.assignment.github.dto.SearchRequest;
import com.assignment.github.exception.GitHubApiException;
import com.assignment.github.service.GitHubRepositoryService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.InputStream;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(GitHubController.class)
class GitHubControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private GitHubRepositoryService service;

    private List<RepositoryDto> mockRepos;

    @BeforeEach
    void setUp() throws Exception {
        try (InputStream is = getClass().getResourceAsStream("/mock-repos.json")) {
            mockRepos = objectMapper.readValue(is, new TypeReference<>() {});
        }
    }

    // ---- POST /api/github/search ----

    @Test
    @DisplayName("POST /search: should return 200, success message, and all 30 repositories")
    void search_validRequest_returns200WithAllRepos() throws Exception {
        when(service.searchAndSave(any(SearchRequest.class))).thenReturn(mockRepos);

        mockMvc.perform(post("/api/github/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"fastapi","language":"Python","sort":"stars"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Repositories fetched and saved successfully")))
                .andExpect(jsonPath("$.repositories", hasSize(30)));
    }

    @Test
    @DisplayName("POST /search: first result should have all required fields from doc")
    void search_validRequest_firstRepoHasAllFields() throws Exception {
        when(service.searchAndSave(any(SearchRequest.class))).thenReturn(mockRepos);

        mockMvc.perform(post("/api/github/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"fastapi","language":"Python","sort":"stars"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repositories[0].id", is(160919119)))
                .andExpect(jsonPath("$.repositories[0].name", is("fastapi")))
                .andExpect(jsonPath("$.repositories[0].description", containsString("FastAPI framework")))
                .andExpect(jsonPath("$.repositories[0].owner", is("fastapi")))
                .andExpect(jsonPath("$.repositories[0].language", is("Python")))
                .andExpect(jsonPath("$.repositories[0].stars", is(97740)))
                .andExpect(jsonPath("$.repositories[0].forks", is(9167)))
                .andExpect(jsonPath("$.repositories[0].lastUpdated", is("2026-04-28T22:15:58Z")));
    }

    @Test
    @DisplayName("POST /search: results should be sorted by stars descending")
    void search_validRequest_resultsSortedByStarsDesc() throws Exception {
        when(service.searchAndSave(any(SearchRequest.class))).thenReturn(mockRepos);

        mockMvc.perform(post("/api/github/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"fastapi","language":"Python","sort":"stars"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repositories[0].stars", is(97740)))
                .andExpect(jsonPath("$.repositories[1].stars", is(35353)))
                .andExpect(jsonPath("$.repositories[29].stars", is(3561)));
    }

    @Test
    @DisplayName("POST /search: should return 'no results' message when empty list returned")
    void search_emptyResults_returnsNoResultsMessage() throws Exception {
        when(service.searchAndSave(any(SearchRequest.class))).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/api/github/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"xyznonexistentrepo123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("No repositories found for the given criteria")))
                .andExpect(jsonPath("$.repositories", hasSize(0)));
    }

    @Test
    @DisplayName("POST /search: should return 400 when query is blank")
    void search_blankQuery_returns400() throws Exception {
        mockMvc.perform(post("/api/github/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("query")));
    }

    @Test
    @DisplayName("POST /search: should return 400 when sort value is invalid")
    void search_invalidSort_returns400() throws Exception {
        mockMvc.perform(post("/api/github/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"spring","sort":"invalid"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /search: should return 502 when GitHub API rate limit is exceeded")
    void search_rateLimitExceeded_returns502() throws Exception {
        when(service.searchAndSave(any())).thenThrow(new GitHubApiException("GitHub API rate limit exceeded. Please add a token or retry later."));

        mockMvc.perform(post("/api/github/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"spring-boot"}
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message", containsString("rate limit exceeded")));
    }

    @Test
    @DisplayName("POST /search: should return 502 when GitHub API returns a generic error")
    void search_genericApiError_returns502() throws Exception {
        when(service.searchAndSave(any())).thenThrow(new GitHubApiException("GitHub API error: 500 Internal Server Error"));

        mockMvc.perform(post("/api/github/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"spring-boot"}
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status", is(502)))
                .andExpect(jsonPath("$.message", containsString("GitHub API error")));
    }

    // ---- GET /api/github/repositories ----

    @Test
    @DisplayName("GET /repositories: should return 200 with all stored repositories and all fields")
    void getRepositories_noFilters_returns200WithAllRepos() throws Exception {
        when(service.getStoredRepositories(null, null, "stars")).thenReturn(mockRepos);

        mockMvc.perform(get("/api/github/repositories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repositories", hasSize(30)))
                .andExpect(jsonPath("$.repositories[0].id", is(160919119)))
                .andExpect(jsonPath("$.repositories[0].name", is("fastapi")))
                .andExpect(jsonPath("$.repositories[0].description", containsString("FastAPI framework")))
                .andExpect(jsonPath("$.repositories[0].owner", is("fastapi")))
                .andExpect(jsonPath("$.repositories[0].language", is("Python")))
                .andExpect(jsonPath("$.repositories[0].stars", is(97740)))
                .andExpect(jsonPath("$.repositories[0].forks", is(9167)))
                .andExpect(jsonPath("$.repositories[0].lastUpdated", is("2026-04-28T22:15:58Z")));
    }

    @Test
    @DisplayName("GET /repositories: should pass language and minStars filters to service")
    void getRepositories_withFilters_filtersApplied() throws Exception {
        List<RepositoryDto> filtered = mockRepos.stream()
                .filter(r -> "Python".equals(r.getLanguage()) && r.getStars() >= 10000)
                .toList();
        when(service.getStoredRepositories("Python", 10000, "stars")).thenReturn(filtered);

        mockMvc.perform(get("/api/github/repositories")
                        .param("language", "Python")
                        .param("minStars", "10000")
                        .param("sort", "stars"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repositories[0].language", is("Python")))
                .andExpect(jsonPath("$.repositories[0].stars", greaterThanOrEqualTo(10000)));
    }

    @Test
    @DisplayName("GET /repositories: should sort by forks when sort=forks")
    void getRepositories_sortByForks_callsServiceWithForks() throws Exception {
        when(service.getStoredRepositories(null, null, "forks")).thenReturn(mockRepos);

        mockMvc.perform(get("/api/github/repositories").param("sort", "forks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repositories", hasSize(30)));
    }

    @Test
    @DisplayName("GET /repositories: should sort by updated date when sort=updated")
    void getRepositories_sortByUpdated_callsServiceWithUpdated() throws Exception {
        when(service.getStoredRepositories(null, null, "updated")).thenReturn(mockRepos);

        mockMvc.perform(get("/api/github/repositories").param("sort", "updated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repositories", hasSize(30)));
    }

    @Test
    @DisplayName("GET /repositories: should return 400 when minStars is negative")
    void getRepositories_negativeMinStars_returns400() throws Exception {
        mockMvc.perform(get("/api/github/repositories")
                        .param("minStars", "-5"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /repositories: should return 400 when sort param is invalid")
    void getRepositories_invalidSort_returns400() throws Exception {
        mockMvc.perform(get("/api/github/repositories")
                        .param("sort", "popularity"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /repositories: should return empty list when no repos match filters")
    void getRepositories_noResults_returnsEmptyList() throws Exception {
        when(service.getStoredRepositories(anyString(), any(), anyString()))
                .thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/github/repositories")
                        .param("language", "Haskell"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repositories", hasSize(0)));
    }
}
