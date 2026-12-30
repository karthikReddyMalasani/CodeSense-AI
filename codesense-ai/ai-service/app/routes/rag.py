from fastapi import APIRouter

from app.rag.pipeline import RagPipeline
from app.schemas.requests import RagIndexRequest, RagQueryRequest
from app.schemas.responses import RagQueryResponse

router = APIRouter()
pipeline = RagPipeline()


@router.post("/index")
async def index_repository(request: RagIndexRequest):
    chunks = [chunk.model_dump() for chunk in request.chunks]
    count = pipeline.retriever.index(request.repository_id, chunks)
    return {
        "repository_id": request.repository_id,
        "source_hash": request.source_hash,
        "indexed_chunks": count,
    }


@router.post("/query", response_model=RagQueryResponse)
async def query_repository(request: RagQueryRequest):
    result = await pipeline.query(
        repository_id=request.repository_id,
        project_id=request.project_id,
        question=request.question,
        top_k=request.top_k,
        vector_candidates=request.vector_candidates,
        keyword_candidates=request.keyword_candidates,
    )
    return result
