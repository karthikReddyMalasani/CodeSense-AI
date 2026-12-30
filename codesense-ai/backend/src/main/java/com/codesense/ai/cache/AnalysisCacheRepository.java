package com.codesense.ai.cache;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AnalysisCacheRepository extends JpaRepository<AnalysisCache, UUID> {
    Optional<AnalysisCache> findByRepositoryIdAndAnalysisTypeAndSourceHash(
        UUID repositoryId, String analysisType, String sourceHash);

    @Modifying
    @Query("delete from AnalysisCache c where c.repository.id = :repositoryId")
    void deleteByRepositoryId(@Param("repositoryId") UUID repositoryId);
}
