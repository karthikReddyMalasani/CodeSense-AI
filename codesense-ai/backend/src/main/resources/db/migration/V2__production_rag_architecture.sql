-- Non-destructive production upgrade for repository intelligence.
CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE repositories
    ADD COLUMN IF NOT EXISTS source_hash VARCHAR(64),
    ADD COLUMN IF NOT EXISTS model_name VARCHAR(255),
    ADD COLUMN IF NOT EXISTS index_version VARCHAR(100);

ALTER TABLE repository_chunks
    ADD COLUMN IF NOT EXISTS source_hash VARCHAR(64),
    ADD COLUMN IF NOT EXISTS model_name VARCHAR(255),
    ADD COLUMN IF NOT EXISTS package_name VARCHAR(1000),
    ADD COLUMN IF NOT EXISTS class_name VARCHAR(500),
    ADD COLUMN IF NOT EXISTS method_name VARCHAR(500),
    ADD COLUMN IF NOT EXISTS embedding_model VARCHAR(255),
    ADD COLUMN IF NOT EXISTS search_vector tsvector,
    ADD COLUMN IF NOT EXISTS embedding_bge_m3 vector(1024);

CREATE INDEX IF NOT EXISTS idx_repositories_source_hash
    ON repositories(source_hash);
CREATE INDEX IF NOT EXISTS idx_chunks_source_hash
    ON repository_chunks(source_hash);
CREATE INDEX IF NOT EXISTS idx_chunks_content_hash
    ON repository_chunks(content_hash);
CREATE INDEX IF NOT EXISTS idx_chunks_package_class
    ON repository_chunks(package_name, class_name);
CREATE INDEX IF NOT EXISTS idx_chunks_embedding_bge_m3
    ON repository_chunks USING hnsw (embedding_bge_m3 vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);
CREATE INDEX IF NOT EXISTS idx_chunks_search_vector
    ON repository_chunks USING gin(search_vector);

CREATE OR REPLACE FUNCTION repository_chunks_update_search_vector()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.search_vector :=
        setweight(to_tsvector('simple', coalesce(NEW.file_path, '')), 'A') ||
        setweight(to_tsvector('simple', coalesce(NEW.symbol_name, '')), 'A') ||
        setweight(to_tsvector('simple', coalesce(NEW.content, '')), 'B');
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_repository_chunks_search_vector ON repository_chunks;
CREATE TRIGGER trg_repository_chunks_search_vector
BEFORE INSERT OR UPDATE OF file_path, symbol_name, content
ON repository_chunks
FOR EACH ROW EXECUTE FUNCTION repository_chunks_update_search_vector();

UPDATE repository_chunks
SET search_vector =
    setweight(to_tsvector('simple', coalesce(file_path, '')), 'A') ||
    setweight(to_tsvector('simple', coalesce(symbol_name, '')), 'A') ||
    setweight(to_tsvector('simple', coalesce(content, '')), 'B')
WHERE search_vector IS NULL;

CREATE TABLE IF NOT EXISTS code_dependencies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    repository_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    source_file VARCHAR(2000) NOT NULL,
    source_symbol VARCHAR(500),
    target_symbol VARCHAR(500) NOT NULL,
    target_file VARCHAR(2000),
    relationship_type VARCHAR(100) NOT NULL,
    source_line INTEGER,
    source_hash VARCHAR(64),
    metadata JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_code_dependencies_project_repo
    ON code_dependencies(project_id, repository_id);
CREATE INDEX IF NOT EXISTS idx_code_dependencies_source
    ON code_dependencies(repository_id, source_symbol);
CREATE INDEX IF NOT EXISTS idx_code_dependencies_source_hash
    ON code_dependencies(source_hash);

CREATE TABLE IF NOT EXISTS analysis_cache (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    repository_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    analysis_type VARCHAR(100) NOT NULL,
    source_hash VARCHAR(64) NOT NULL,
    model_name VARCHAR(255),
    result JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_analysis_cache UNIQUE (project_id, repository_id, analysis_type, source_hash)
);

CREATE INDEX IF NOT EXISTS idx_analysis_cache_lookup
    ON analysis_cache(project_id, repository_id, analysis_type, source_hash);

CREATE TABLE IF NOT EXISTS chat_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    repository_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    title VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS chat_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id UUID NOT NULL REFERENCES chat_sessions(id) ON DELETE CASCADE,
    role VARCHAR(50) NOT NULL,
    content TEXT NOT NULL,
    sources JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_chat_sessions_project_repo
    ON chat_sessions(project_id, repository_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_session
    ON chat_messages(session_id, created_at);
