package com.assignment.github.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class RepositoryListResponse {
    private List<RepositoryDto> repositories;
}
