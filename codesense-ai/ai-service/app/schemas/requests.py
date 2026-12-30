from pydantic import BaseModel, Field
from typing import Any, Dict, List, Optional


class EmbeddingRequest(BaseModel):
    texts: List[str] = Field(..., min_length=1)
    model: Optional[str] = None


class RagChunk(BaseModel):
    id: Optional[str] = None
    repository_id: str
    file_path: str
    content: str
    start_line: Optional[int] = None
    end_line: Optional[int] = None
    symbol_name: Optional[str] = None
    symbol_type: Optional[str] = None
    metadata: Dict[str, Any] = Field(default_factory=dict)


class RagIndexRequest(BaseModel):
    repository_id: str
    project_id: str
    source_hash: str
    chunks: List[RagChunk]


class RagQueryRequest(BaseModel):
    question: str = Field(..., min_length=1)
    repository_id: str
    project_id: str
    top_k: int = Field(default=5, ge=1, le=20)
    vector_candidates: int = Field(default=30, ge=1, le=100)
    keyword_candidates: int = Field(default=30, ge=1, le=100)


class GenerationRequest(BaseModel):
    prompt: Optional[str] = None
    messages: Optional[List[Dict[str, str]]] = None
    model: Optional[str] = None
    temperature: float = Field(default=0.1, ge=0, le=2)
    max_tokens: int = Field(default=1024, ge=1, le=8192)


class DocumentationRequest(BaseModel):
    repository_id: str
    project_id: str
    documentation_type: str = "README"
    source_hash: Optional[str] = None


class CodeReviewRequest(BaseModel):
    repository_id: str
    project_id: str
    question: Optional[str] = None
