# GitHub Repository Searcher

A Spring Boot REST API that searches GitHub repositories via the GitHub REST API, persists results in PostgreSQL, and exposes endpoints to query stored data with filters.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Setup & Run](#setup--run)
- [API Documentation](#api-documentation)
- [Running Tests](#running-tests)
- [Design Decisions](#design-decisions)

---

## Tech Stack

| Layer        | Technology                          |
|--------------|-------------------------------------|
| Language     | Java 17                             |
| Framework    | Spring Boot 3.2                     |
| Database     | PostgreSQL                          |
| ORM          | Spring Data JPA / Hibernate         |
| HTTP Client  | Spring `RestTemplate`               |
| Validation   | Spring Validation (Jakarta)         |
| Testing      | JUnit 5, Mockito, Spring MVC Test   |
| API Docs     | SpringDoc OpenAPI 2.3 (Swagger UI)  |
| Build Tool   | Maven                               |

---

## Project Structure

```
src/
├── main/java/com/assignment/github/
│   ├── GitHubRepoSearcherApplication.java   # Entry point
│   ├── config/
│   │   └── AppConfig.java                   # RestTemplate bean
│   ├── controller/
│   │   └── GitHubController.java            # REST endpoints
│   ├── dto/
│   │   ├── SearchRequest.java               # POST /search request body
│   │   ├── SearchResponse.java              # POST /search response
│   │   ├── RepositoryDto.java               # Shared repository data shape
│   │   ├── RepositoryListResponse.java      # GET /repositories response
│   │   └── GitHubSearchResponse.java        # GitHub API response mapping
│   ├── exception/
│   │   ├── GitHubApiException.java          # Custom exception
│   │   └── GlobalExceptionHandler.java      # Centralized error handling
│   ├── model/
│   │   └── Repository.java                  # JPA entity
│   ├── repository/
│   │   └── RepositoryRepository.java        # JPA repository + custom JPQL
│   └── service/
│       ├── GitHubRepositoryService.java     # Service interface
│       ├── GitHubRepositoryServiceImpl.java # Business logic (upsert, filter)
│       ├── GitHubApiClient.java             # GitHub API HTTP client
│       └── RepositoryMapper.java            # Entity <-> DTO mapping
└── test/java/com/assignment/github/
    ├── controller/
    │   └── GitHubControllerTest.java        # MockMvc slice tests
    ├── repository/
    │   └── RepositoryRepositoryTest.java         # DB integration tests (H2)
    └── service/
        └── GitHubRepositoryServiceImplTest.java  # Unit tests with Mockito
```

---

## Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL 13+

---

## Setup & Run

### 1. Create the PostgreSQL database

```sql
CREATE DATABASE github_repos;
```

### 2. Configure `application.properties`

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/github_repos
spring.datasource.username=YOUR_DB_USER
spring.datasource.password=YOUR_DB_PASSWORD

# Optional: add a GitHub personal access token to avoid rate limiting (60 req/hr unauthenticated)
# github.api.token=ghp_your_token_here
```

### 3. Build and run

```bash
mvn clean install
mvn spring-boot:run
```

The application starts at `http://localhost:8085`.

> **Note on GitHub Rate Limits:** Unauthenticated requests are limited to 60/hour. To increase this to 5000/hour, generate a [GitHub Personal Access Token](https://github.com/settings/tokens) and set it in `application.properties`.

---

## API Documentation

### Interactive Swagger UI

Once the application is running, open your browser at:

```
http://localhost:8085/swagger-ui.html
```

This gives you a full interactive UI to explore and test all endpoints without Postman or curl. The raw OpenAPI JSON spec is available at `http://localhost:8085/api-docs`.

---

### 1. Search GitHub Repositories

Fetches repositories from GitHub and saves them to the database (upsert by GitHub ID).

**Endpoint:** `POST /api/github/search`

**Request Body:**

```json
{
  "query": "spring-boot",
  "language": "Java",
  "sort": "stars"
}
```

| Field      | Type   | Required | Values                        | Default  |
|------------|--------|----------|-------------------------------|----------|
| `query`    | String | ✅ Yes   | Any search term               | —        |
| `language` | String | ❌ No    | e.g. `Java`, `Python`, `Go`   | null     |
| `sort`     | String | ❌ No    | `stars`, `forks`, `updated`   | `stars`  |

**Success Response** `200 OK`:

```json
{
  "message": "Repositories fetched and saved successfully",
  "repositories": [
    {
      "id": 123456,
      "name": "spring-boot-example",
      "description": "An example repository for Spring Boot",
      "owner": "user123",
      "language": "Java",
      "stars": 450,
      "forks": 120,
      "lastUpdated": "2024-01-01T12:00:00Z",
      "htmlUrl": "https://github.com/user123/spring-boot-example",
      "openIssues": 5,
      "watchers": 450,
      "defaultBranch": "main"
    }
  ]
}
```

**Error Responses:**

| Status | Scenario                                   |
|--------|--------------------------------------------|
| 400    | Blank query or invalid sort value          |
| 502    | GitHub API error or rate limit exceeded    |
| 500    | Unexpected server error                    |

---

### 2. Retrieve Stored Repositories

Queries repositories stored in the local database with optional filters.

**Endpoint:** `GET /api/github/repositories`

**Query Parameters:**

| Parameter   | Type    | Required | Description                                    |
|-------------|---------|----------|------------------------------------------------|
| `language`  | String  | ❌ No    | Filter by programming language (case-insensitive) |
| `minStars`  | Integer | ❌ No    | Minimum stars count (≥ 0)                       |
| `sort`      | String  | ❌ No    | `stars` (default), `forks`, or `updated`        |

**Example Request:**

```
GET /api/github/repositories?language=Java&minStars=100&sort=stars
```

**Success Response** `200 OK`:

```json
{
  "repositories": [
    {
      "id": 123456,
      "name": "spring-boot-example",
      "description": "An example repository for Spring Boot",
      "owner": "user123",
      "language": "Java",
      "stars": 450,
      "forks": 120,
      "lastUpdated": "2024-01-01T12:00:00Z",
      "htmlUrl": "https://github.com/user123/spring-boot-example",
      "openIssues": 5,
      "watchers": 450,
      "defaultBranch": "main"
    }
  ]
}
```

**Error Responses:**

| Status | Scenario                              |
|--------|---------------------------------------|
| 400    | `minStars` < 0 or invalid `sort` value |

---

## Postman Quick Start

1. Import the base URL: `http://localhost:8085`
2. **Search:** `POST /api/github/search` → Body: `{"query":"spring-boot","language":"Java","sort":"stars"}`
3. **Retrieve:** `GET /api/github/repositories?language=Java&minStars=100&sort=stars`

---

## Running Tests

Tests use H2 in-memory database — no PostgreSQL required.

```bash
mvn test
```

### Test Coverage

| Test Class                          | Type                    | Scenarios Covered                                                          |
|-------------------------------------|-------------------------|----------------------------------------------------------------------------|
| `GitHubControllerTest`              | Spring MVC Slice        | Valid requests (30 real repos fixture), all response fields, sort variants, validation errors, 502s |
| `GitHubRepositoryServiceImplTest`   | Unit (Mockito)          | Insert, upsert, null/empty GitHub response, sort resolution, API exception propagation, filter variants |
| `RepositoryRepositoryTest`          | DB Integration (H2)     | Actual DB save, upsert, findByGithubId, language filter (case-insensitive), minStars filter, sort by stars/forks/lastUpdated |

---

## Design Decisions

### Upsert by GitHub ID
Repositories are uniquely identified by their GitHub-assigned numeric ID. On each search, the service checks for an existing record by `github_id` and updates it if found, rather than duplicating.

### Service Interface + Implementation
`GitHubRepositoryService` defines the contract; `GitHubRepositoryServiceImpl` provides the implementation. This follows the Open/Closed principle and makes the service easy to mock in tests.

### Separation of Concerns
- `GitHubApiClient` — all HTTP communication with GitHub
- `RepositoryMapper` — all entity↔DTO transformations
- `GitHubRepositoryServiceImpl` — orchestration / business logic
- `GlobalExceptionHandler` — centralized error formatting

### Custom JPQL for Flexible Filtering
The `findWithFilters` query in `RepositoryRepository` uses conditional CASE expressions in ORDER BY to support dynamic sort fields without building queries imperatively.

### Error Handling
- Rate limit / auth errors from GitHub → `502 Bad Gateway` with a descriptive message
- Validation failures → `400 Bad Request` with field-level details
- Unexpected errors → `500 Internal Server Error` (message hidden from client, logged server-side)
