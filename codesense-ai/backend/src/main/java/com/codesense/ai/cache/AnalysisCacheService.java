package com.codesense.ai.cache;

import com.codesense.project.model.Project;
import com.codesense.repository.model.Repository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisCacheService {
    private final AnalysisCacheRepository repository;
    private final ObjectMapper objectMapper;

    public Optional<JsonNode> get(Repository repo, String analysisType, String sourceHash) {
        return repository.findByRepositoryIdAndAnalysisTypeAndSourceHash(
                repo.getId(), analysisType, sourceHash)
            .map(cache -> {
                try {
                    return objectMapper.readTree(cache.getResult());
                } catch (Exception e) {
                    log.warn("Invalid cached JSON for repo={}, type={}", repo.getId(), analysisType);
                    return null;
                }
            });
    }

    @Transactional
    public void put(Project project, Repository repo, String analysisType,
                    String sourceHash, String modelName, JsonNode result) {
        AnalysisCache cache = repository.findByRepositoryIdAndAnalysisTypeAndSourceHash(
                repo.getId(), analysisType, sourceHash).orElseGet(() ->
            AnalysisCache.builder()
                .project(project)
                .repository(repo)
                .analysisType(analysisType)
                .sourceHash(sourceHash)
                .build());
        try {
            cache.setResult(objectMapper.writeValueAsString(result));
        } catch (Exception e) {
            throw new IllegalStateException("Could not serialize analysis cache result", e);
        }
        cache.setModelName(modelName);
        repository.save(cache);
    }

    @Transactional
    public void invalidate(UUID repositoryId) {
        repository.deleteByRepositoryId(repositoryId);
    }
}
