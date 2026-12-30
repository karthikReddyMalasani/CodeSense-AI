from pydantic import BaseModel, Field
from typing import Dict, List, Optional


class SourceReference(BaseModel):
    file_path: str
    start_line: Optional[int] = None
    end_line: Optional[int] = None
    symbol_name: Optional[str] = None


class EmbeddingResponse(BaseModel):
    embeddings: List[List[float]]
    dimension: int
    model: str


class RagQueryResponse(BaseModel):
    answer: str
    sources: List[SourceReference]
    model: str
    context_sufficient: bool


class GenerationResponse(BaseModel):
    generated_text: str
    model: str
    choices: List[Dict] = Field(default_factory=list)


class HealthResponse(BaseModel):
    status: str
    llm_provider: str
    llm_model: str
    embedding_model: str
    reranker_enabled: bool
