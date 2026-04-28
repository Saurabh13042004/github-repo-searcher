package com.assignment.github.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class SearchRequest {

    @NotBlank(message = "Query must not be blank")
    private String query;

    private String language;

    @Pattern(regexp = "stars|forks|updated", message = "Sort must be one of: stars, forks, updated")
    private String sort = "stars";
}
