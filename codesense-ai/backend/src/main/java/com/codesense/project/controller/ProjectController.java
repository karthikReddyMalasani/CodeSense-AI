package com.codesense.project.controller;

import com.codesense.common.dto.ApiResponse;
import com.codesense.project.dto.CreateProjectRequest;
import com.codesense.project.dto.ProjectDto;
import com.codesense.project.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import com.codesense.ai.dto.ChatRequestDto;
import com.codesense.ai.dto.ChatResponseDto;
import com.codesense.ai.ingestion.IngestionService;
import com.codesense.ai.rag.RagService;
import com.codesense.integration.parser.dto.ParsedRepositoryDTO;
import com.codesense.parser.service.DatabaseDesignGenerator;
import com.codesense.parser.service.DependencyAnalysisService;
import com.codesense.parser.service.HighLevelDesignGenerator;
import com.codesense.parser.service.LowLevelDesignGenerator;
import com.codesense.parser.service.RepositoryParserService;
import com.codesense.repository.model.Repository;
import com.codesense.repository.repository.RepositoryRepo;
import com.codesense.common.exception.ResourceNotFoundException;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "Projects", description = "Project management APIs")
@SecurityRequirement(name = "bearerAuth")
public class ProjectController {

    private final ProjectService projectService;
    private final RepositoryRepo repositoryRepo;
    private final IngestionService ingestionService;
    private final RagService ragService;
    private final RepositoryParserService repositoryParserService;
    private final HighLevelDesignGenerator highLevelDesignGenerator;
    private final LowLevelDesignGenerator lowLevelDesignGenerator;
    private final DatabaseDesignGenerator databaseDesignGenerator;
    private final DependencyAnalysisService dependencyAnalysisService;

    @PostMapping
    @Operation(summary = "Create a new project")
    public ResponseEntity<ApiResponse<ProjectDto>> createProject(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CreateProjectRequest request) {
        ProjectDto project = projectService.createProject(userDetails.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Project created", project));
    }

    @GetMapping
    @Operation(summary = "List all projects for current user")
    public ResponseEntity<ApiResponse<List<ProjectDto>>> getProjects(
            @AuthenticationPrincipal UserDetails userDetails) {
        List<ProjectDto> projects = projectService.getProjects(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(projects));
    }

    @GetMapping("/{projectId}")
    @Operation(summary = "Get a project by ID")
    public ResponseEntity<ApiResponse<ProjectDto>> getProject(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        ProjectDto project = projectService.getProject(userDetails.getUsername(), projectId);
        return ResponseEntity.ok(ApiResponse.success(project));
    }

    @PostMapping("/{projectId}/index")
    @Operation(summary = "Index the project's repository for repository-aware RAG")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> indexProject(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        projectService.getProject(userDetails.getUsername(), projectId);
        Repository repository = requirePrimaryRepository(projectId);
        ingestionService.ingestRepositoryAsync(repository.getId());
        return ResponseEntity.accepted().body(ApiResponse.success("Repository indexing started", java.util.Map.of(
            "repositoryId", repository.getId(),
            "status", "INDEXING"
        )));
    }

    @PostMapping("/{projectId}/chat")
    @Operation(summary = "Chat with the project's primary repository")
    public ResponseEntity<ApiResponse<ChatResponseDto>> chatProject(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId,
            @Valid @RequestBody ChatRequestDto request) {
        projectService.getProject(userDetails.getUsername(), projectId);
        Repository repository = requirePrimaryRepository(projectId);
        request.setProjectId(projectId);
        request.setRepositoryId(repository.getId());
        return ResponseEntity.ok(ApiResponse.success(
            ragService.chat(userDetails.getUsername(), request)));
    }

    @GetMapping("/{projectId}/architecture/hld")
    @Operation(summary = "Generate a source-derived HLD")
    public ResponseEntity<ApiResponse<Object>> getHld(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        projectService.getProject(userDetails.getUsername(), projectId);
        Repository repository = requirePrimaryRepository(projectId);
        ParsedRepositoryDTO parsed = repositoryParserService.parseRepository(repository.getId());
        return ResponseEntity.ok(ApiResponse.success(
            highLevelDesignGenerator.generate(parsed)));
    }

    @GetMapping("/{projectId}/architecture/lld")
    @Operation(summary = "Generate a source-derived Mermaid LLD")
    public ResponseEntity<ApiResponse<Object>> getLld(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        projectService.getProject(userDetails.getUsername(), projectId);
        Repository repository = requirePrimaryRepository(projectId);
        ParsedRepositoryDTO parsed = repositoryParserService.parseRepository(repository.getId());
        return ResponseEntity.ok(ApiResponse.success(
            lowLevelDesignGenerator.generate(parsed)));
    }

    @GetMapping("/{projectId}/architecture/database")
    @Operation(summary = "Generate an evidence-backed database ER diagram")
    public ResponseEntity<ApiResponse<Object>> getDatabaseArchitecture(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        projectService.getProject(userDetails.getUsername(), projectId);
        Repository repository = requirePrimaryRepository(projectId);
        ParsedRepositoryDTO parsed = repositoryParserService.parseRepository(repository.getId());
        return ResponseEntity.ok(ApiResponse.success(
            databaseDesignGenerator.generate(parsed)));
    }

    @GetMapping("/{projectId}/dependencies")
    @Operation(summary = "Generate the repository dependency graph")
    public ResponseEntity<ApiResponse<Object>> getDependencies(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        projectService.getProject(userDetails.getUsername(), projectId);
        Repository repository = requirePrimaryRepository(projectId);
        ParsedRepositoryDTO parsed = repositoryParserService.parseRepository(repository.getId());
        return ResponseEntity.ok(ApiResponse.success(parsed));
    }

    @PostMapping("/{projectId}/analyze")
    @Operation(summary = "Start repository parsing and indexing")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> analyzeProject(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        projectService.getProject(userDetails.getUsername(), projectId);
        Repository repository = requirePrimaryRepository(projectId);
        ingestionService.ingestRepositoryAsync(repository.getId());
        repositoryParserService.parseRepository(repository.getId());
        return ResponseEntity.accepted().body(ApiResponse.success("Repository analysis started", java.util.Map.of(
            "repositoryId", repository.getId(),
            "status", "ANALYSIS_STARTED",
            "sourceHash", repository.getSourceHash() == null ? "" : repository.getSourceHash()
        )));
    }

    @GetMapping("/{projectId}/analysis")
    @Operation(summary = "Get repository analysis status and source hash")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> getAnalysis(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        projectService.getProject(userDetails.getUsername(), projectId);
        Repository repository = requirePrimaryRepository(projectId);
        return ResponseEntity.ok(ApiResponse.success(java.util.Map.of(
            "repositoryId", repository.getId(),
            "ingestionStatus", repository.getIngestionStatus(),
            "analysisStatus", repository.getAnalysisStatus(),
            "sourceHash", repository.getSourceHash() == null ? "" : repository.getSourceHash()
        )));
    }

    private Repository requirePrimaryRepository(UUID projectId) {
        return repositoryRepo.findByProjectIdOrderByCreatedAtDesc(projectId)
            .stream()
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException(
                "Repository", "No repository is associated with project " + projectId));
    }

    @DeleteMapping("/{projectId}")
    @Operation(summary = "Delete a project")
    public ResponseEntity<ApiResponse<Void>> deleteProject(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable UUID projectId) {
        projectService.deleteProject(userDetails.getUsername(), projectId);
        return ResponseEntity.ok(ApiResponse.success("Project deleted", null));
    }
}
