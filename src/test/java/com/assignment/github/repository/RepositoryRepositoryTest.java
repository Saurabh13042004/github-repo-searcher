package com.assignment.github.repository;

import com.assignment.github.model.Repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class RepositoryRepositoryTest {

    @Autowired
    private RepositoryRepository repositoryRepository;

    @BeforeEach
    void setUp() {
        repositoryRepository.deleteAll();

        repositoryRepository.save(Repository.builder()
                .githubId(1L)
                .name("spring-boot-example")
                .description("A Spring Boot example")
                .ownerName("user1")
                .language("Java")
                .starsCount(500)
                .forksCount(100)
                .lastUpdated(Instant.parse("2024-03-01T00:00:00Z"))
                .build());

        repositoryRepository.save(Repository.builder()
                .githubId(2L)
                .name("django-rest")
                .description("A Django REST framework example")
                .ownerName("user2")
                .language("Python")
                .starsCount(300)
                .forksCount(200)
                .lastUpdated(Instant.parse("2024-01-01T00:00:00Z"))
                .build());

        repositoryRepository.save(Repository.builder()
                .githubId(3L)
                .name("react-app")
                .description("A React application")
                .ownerName("user3")
                .language("JavaScript")
                .starsCount(150)
                .forksCount(50)
                .lastUpdated(Instant.parse("2024-06-01T00:00:00Z"))
                .build());
    }

    // ---- Save / Upsert ----

    @Test
    @DisplayName("save: should persist a new repository to the database")
    void save_newRepo_persistsToDatabase() {
        Repository repo = Repository.builder()
                .githubId(99L)
                .name("new-repo")
                .ownerName("owner")
                .language("Go")
                .starsCount(10)
                .forksCount(2)
                .build();

        Repository saved = repositoryRepository.save(repo);

        assertThat(saved.getGithubId()).isEqualTo(99L);
        assertThat(repositoryRepository.count()).isEqualTo(4);
    }

    @Test
    @DisplayName("save: should update an existing repository when saved again (upsert)")
    void save_existingRepo_updatesInsteadOfDuplicate() {
        Optional<Repository> existing = repositoryRepository.findByGithubId(1L);
        assertThat(existing).isPresent();

        Repository repo = existing.get();
        repo.setStarsCount(9999);
        repo.setDescription("Updated description");
        repositoryRepository.save(repo);

        Optional<Repository> updated = repositoryRepository.findByGithubId(1L);
        assertThat(updated).isPresent();
        assertThat(updated.get().getStarsCount()).isEqualTo(9999);
        assertThat(updated.get().getDescription()).isEqualTo("Updated description");
        assertThat(repositoryRepository.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("findByGithubId: should return repository when it exists")
    void findByGithubId_exists_returnsRepo() {
        Optional<Repository> result = repositoryRepository.findByGithubId(1L);

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("spring-boot-example");
        assertThat(result.get().getOwnerName()).isEqualTo("user1");
    }

    @Test
    @DisplayName("findByGithubId: should return empty when repository does not exist")
    void findByGithubId_notExists_returnsEmpty() {
        Optional<Repository> result = repositoryRepository.findByGithubId(999L);

        assertThat(result).isEmpty();
    }

    // ---- findWithFilters ----

    @Test
    @DisplayName("findWithFilters: no filters should return all repositories sorted by stars desc")
    void findWithFilters_noFilters_returnsAllSortedByStars() {
        List<Repository> result = repositoryRepository.findWithFilters(null, null, "starsCount");

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getStarsCount()).isEqualTo(500);
        assertThat(result.get(1).getStarsCount()).isEqualTo(300);
        assertThat(result.get(2).getStarsCount()).isEqualTo(150);
    }

    @Test
    @DisplayName("findWithFilters: language filter should return only matching repos")
    void findWithFilters_languageFilter_returnsOnlyJava() {
        List<Repository> result = repositoryRepository.findWithFilters("Java", null, "starsCount");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getLanguage()).isEqualTo("Java");
        assertThat(result.get(0).getName()).isEqualTo("spring-boot-example");
    }

    @Test
    @DisplayName("findWithFilters: language filter should be case-insensitive")
    void findWithFilters_languageFilter_isCaseInsensitive() {
        List<Repository> result = repositoryRepository.findWithFilters("java", null, "starsCount");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getLanguage()).isEqualTo("Java");
    }

    @Test
    @DisplayName("findWithFilters: minStars filter should return only repos with stars >= minStars")
    void findWithFilters_minStarsFilter_returnsAboveThreshold() {
        List<Repository> result = repositoryRepository.findWithFilters(null, 400, "starsCount");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStarsCount()).isEqualTo(500);
    }

    @Test
    @DisplayName("findWithFilters: combined language and minStars filters")
    void findWithFilters_languageAndMinStars_combined() {
        List<Repository> result = repositoryRepository.findWithFilters("Python", 200, "starsCount");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("django-rest");
    }

    @Test
    @DisplayName("findWithFilters: sort by forksCount desc")
    void findWithFilters_sortByForks_returnsSortedByForksDesc() {
        List<Repository> result = repositoryRepository.findWithFilters(null, null, "forksCount");

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getForksCount()).isEqualTo(200);
        assertThat(result.get(1).getForksCount()).isEqualTo(100);
        assertThat(result.get(2).getForksCount()).isEqualTo(50);
    }

    @Test
    @DisplayName("findWithFilters: sort by lastUpdated desc")
    void findWithFilters_sortByLastUpdated_returnsSortedByDateDesc() {
        List<Repository> result = repositoryRepository.findWithFilters(null, null, "lastUpdated");

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getName()).isEqualTo("react-app");
        assertThat(result.get(1).getName()).isEqualTo("spring-boot-example");
        assertThat(result.get(2).getName()).isEqualTo("django-rest");
    }

    @Test
    @DisplayName("findWithFilters: should return empty list when no repos match filters")
    void findWithFilters_noMatch_returnsEmptyList() {
        List<Repository> result = repositoryRepository.findWithFilters("Rust", null, "starsCount");

        assertThat(result).isEmpty();
    }
}
