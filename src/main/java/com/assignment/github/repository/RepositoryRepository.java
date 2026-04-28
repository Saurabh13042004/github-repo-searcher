package com.assignment.github.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

@org.springframework.stereotype.Repository
public interface RepositoryRepository extends JpaRepository<com.assignment.github.model.Repository, Long> {

    Optional<com.assignment.github.model.Repository> findByGithubId(Long githubId);

    /**
     * Retrieve repositories with optional filters for language and minimum stars,
     * sorted by the specified field.
     *
     * @param language  optional language filter (null means no filter)
     * @param minStars  optional minimum stars filter (null means no filter)
     * @param sortField column to sort by: "starsCount", "forksCount", or "lastUpdated"
     */
    @Query("SELECT r FROM Repository r " +
           "WHERE (:language IS NULL OR LOWER(r.language) = LOWER(CAST(:language AS String))) " +
           "AND (:minStars IS NULL OR r.starsCount >= :minStars) " +
           "ORDER BY " +
           "CASE WHEN :sortField = 'starsCount' THEN r.starsCount END DESC, " +
           "CASE WHEN :sortField = 'forksCount' THEN r.forksCount END DESC, " +
           "CASE WHEN :sortField = 'lastUpdated' THEN r.lastUpdated END DESC")
    List<com.assignment.github.model.Repository> findWithFilters(
            @Param("language") String language,
            @Param("minStars") Integer minStars,
            @Param("sortField") String sortField
    );
}
