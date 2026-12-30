from fastapi import APIRouter
from pydantic import BaseModel, Field
from typing import List

from app.services.reranking_service import RerankingService

router = APIRouter()
reranker = RerankingService()


class RerankRequest(BaseModel):
    query: str
    documents: List[str]
    top_k: int = Field(default=5, ge=1)


@router.post("/rerank")
async def rerank(request: RerankRequest):
    chunks = [{"content": document} for document in request.documents]
    return {"documents": reranker.rerank(request.query, chunks, request.top_k)}
