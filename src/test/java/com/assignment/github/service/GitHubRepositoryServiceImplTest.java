package com.assignment.github.service;

import com.assignment.github.dto.GitHubSearchResponse;
import com.assignment.github.dto.RepositoryDto;
import com.assignment.github.dto.SearchRequest;
import com.assignment.github.exception.GitHubApiException;
import com.assignment.github.model.Repository;
import com.assignment.github.repository.RepositoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GitHubRepositoryServiceImplTest {

    @Mock private GitHubApiClient gitHubApiClient;
    @Mock private RepositoryRepository repositoryRepository;
    @Mock private RepositoryMapper mapper;

    @InjectMocks
    private GitHubRepositoryServiceImpl service;

    private SearchRequest request;
    private GitHubSearchResponse.GitHubRepoItem item;
    private GitHubSearchResponse response;
    private Repository repoEntity;
    private RepositoryDto repoDto;

    @BeforeEach
    void setUp() {
        request = new SearchRequest();
        request.setQuery("spring-boot");
        request.setLanguage("Java");
        request.setSort("stars");

        GitHubSearchResponse.GitHubOwner owner = new GitHubSearchResponse.GitHubOwner();
        owner.setLogin("user123");

        item = new GitHubSearchResponse.GitHubRepoItem();
        item.setId(123456L);
        item.setName("spring-boot-example");
        item.setDescription("An example Spring Boot repo");
        item.setOwner(owner);
        item.setLanguage("Java");
        item.setStargazersCount(450);
        item.setForksCount(120);
        item.setUpdatedAt("2024-01-01T12:00:00Z");

        response = new GitHubSearchResponse();
        response.setItems(List.of(item));

        repoEntity = Repository.builder()
                .githubId(123456L)
                .name("spring-boot-example")
                .description("An example Spring Boot repo")
                .ownerName("user123")
                .language("Java")
                .starsCount(450)
                .forksCount(120)
                .build();

        repoDto = RepositoryDto.builder()
                .id(123456L)
                .name("spring-boot-example")
                .description("An example Spring Boot repo")
                .owner("user123")
                .language("Java")
                .stars(450)
                .forks(120)
                .build();
    }

    // ---- searchAndSave ----

    @Test
    @DisplayName("searchAndSave: should fetch from GitHub, insert new repo, and return DTOs")
    void searchAndSave_success_insertsNew() {
        when(gitHubApiClient.searchRepositories("spring-boot", "Java", "stars")).thenReturn(response);
        when(repositoryRepository.findByGithubId(123456L)).thenReturn(Optional.empty());
        when(mapper.toEntity(item)).thenReturn(repoEntity);
        when(repositoryRepository.save(repoEntity)).thenReturn(repoEntity);
        when(mapper.toDto(repoEntity)).thenReturn(repoDto);

        List<RepositoryDto> result = service.searchAndSave(request);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(123456L);
        assertThat(result.get(0).getName()).isEqualTo("spring-boot-example");
        assertThat(result.get(0).getOwner()).isEqualTo("user123");
        assertThat(result.get(0).getLanguage()).isEqualTo("Java");
        assertThat(result.get(0).getStars()).isEqualTo(450);
        assertThat(result.get(0).getForks()).isEqualTo(120);
        verify(repositoryRepository).save(repoEntity);
        verify(mapper, never()).updateEntity(any(), any());
    }

    @Test
    @DisplayName("searchAndSave: should update existing repository instead of inserting duplicate (upsert)")
    void searchAndSave_upsert_updatesExisting() {
        when(gitHubApiClient.searchRepositories(anyString(), anyString(), anyString())).thenReturn(response);
        when(repositoryRepository.findByGithubId(123456L)).thenReturn(Optional.of(repoEntity));
        when(repositoryRepository.save(repoEntity)).thenReturn(repoEntity);
        when(mapper.toDto(repoEntity)).thenReturn(repoDto);

        List<RepositoryDto> result = service.searchAndSave(request);

        assertThat(result).hasSize(1);
        verify(mapper).updateEntity(repoEntity, item);
        verify(mapper, never()).toEntity(any());
        verify(repositoryRepository).save(repoEntity);
    }

    @Test
    @DisplayName("searchAndSave: should return empty list when GitHub returns no items")
    void searchAndSave_emptyResults_returnsEmptyList() {
        response.setItems(Collections.emptyList());
        when(gitHubApiClient.searchRepositories(anyString(), any(), anyString())).thenReturn(response);

        List<RepositoryDto> result = service.searchAndSave(request);

        assertThat(result).isEmpty();
        verify(repositoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("searchAndSave: should return empty list when GitHub response has null items (invalid response)")
    void searchAndSave_nullItems_returnsEmptyList() {
        response.setItems(null);
        when(gitHubApiClient.searchRepositories(anyString(), any(), anyString())).thenReturn(response);

        List<RepositoryDto> result = service.searchAndSave(request);

        assertThat(result).isEmpty();
        verify(repositoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("searchAndSave: should propagate GitHubApiException when rate limit is exceeded")
    void searchAndSave_rateLimitExceeded_propagatesException() {
        when(gitHubApiClient.searchRepositories(anyString(), any(), anyString()))
                .thenThrow(new GitHubApiException("GitHub API rate limit exceeded. Please add a token or retry later."));

        assertThatThrownBy(() -> service.searchAndSave(request))
                .isInstanceOf(GitHubApiException.class)
                .hasMessageContaining("rate limit exceeded");
    }

    @Test
    @DisplayName("searchAndSave: should propagate GitHubApiException for generic API errors")
    void searchAndSave_genericApiError_propagatesException() {
        when(gitHubApiClient.searchRepositories(anyString(), any(), anyString()))
                .thenThrow(new GitHubApiException("GitHub API error: 503 Service Unavailable"));

        assertThatThrownBy(() -> service.searchAndSave(request))
                .isInstanceOf(GitHubApiException.class)
                .hasMessageContaining("GitHub API error");
    }

    // ---- getStoredRepositories ----

    @Test
    @DisplayName("getStoredRepositories: should call repository with sort field 'starsCount' for sort=stars")
    void getStoredRepositories_sortByStars() {
        when(repositoryRepository.findWithFilters("Java", 100, "starsCount")).thenReturn(List.of(repoEntity));
        when(mapper.toDto(repoEntity)).thenReturn(repoDto);

        List<RepositoryDto> result = service.getStoredRepositories("Java", 100, "stars");

        assertThat(result).hasSize(1);
        verify(repositoryRepository).findWithFilters("Java", 100, "starsCount");
    }

    @Test
    @DisplayName("getStoredRepositories: should resolve 'forks' sort to 'forksCount' field")
    void getStoredRepositories_sortByForks() {
        when(repositoryRepository.findWithFilters(null, null, "forksCount")).thenReturn(Collections.emptyList());

        service.getStoredRepositories(null, null, "forks");

        verify(repositoryRepository).findWithFilters(null, null, "forksCount");
    }

    @Test
    @DisplayName("getStoredRepositories: should resolve 'updated' sort to 'lastUpdated' field")
    void getStoredRepositories_sortByUpdated() {
        when(repositoryRepository.findWithFilters(null, null, "lastUpdated")).thenReturn(Collections.emptyList());

        service.getStoredRepositories(null, null, "updated");

        verify(repositoryRepository).findWithFilters(null, null, "lastUpdated");
    }

    @Test
    @DisplayName("getStoredRepositories: null sort should default to 'starsCount'")
    void getStoredRepositories_nullSort_defaultsToStars() {
        when(repositoryRepository.findWithFilters(null, null, "starsCount")).thenReturn(Collections.emptyList());

        service.getStoredRepositories(null, null, null);

        verify(repositoryRepository).findWithFilters(null, null, "starsCount");
    }

    @Test
    @DisplayName("getStoredRepositories: should filter by language only")
    void getStoredRepositories_languageFilterOnly() {
        when(repositoryRepository.findWithFilters("Python", null, "starsCount")).thenReturn(List.of(repoEntity));
        when(mapper.toDto(repoEntity)).thenReturn(repoDto);

        List<RepositoryDto> result = service.getStoredRepositories("Python", null, "stars");

        assertThat(result).hasSize(1);
        verify(repositoryRepository).findWithFilters("Python", null, "starsCount");
    }

    @Test
    @DisplayName("getStoredRepositories: should filter by minStars only")
    void getStoredRepositories_minStarsFilterOnly() {
        when(repositoryRepository.findWithFilters(null, 500, "starsCount")).thenReturn(List.of(repoEntity));
        when(mapper.toDto(repoEntity)).thenReturn(repoDto);

        List<RepositoryDto> result = service.getStoredRepositories(null, 500, "stars");

        assertThat(result).hasSize(1);
        verify(repositoryRepository).findWithFilters(null, 500, "starsCount");
    }
}
