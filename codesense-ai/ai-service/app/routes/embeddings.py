from fastapi import APIRouter

from app.config import settings
from app.schemas.requests import EmbeddingRequest
from app.schemas.responses import EmbeddingResponse
from app.services.embedding_service import BgeM3EmbeddingService

router = APIRouter()
embedding_service = BgeM3EmbeddingService()


@router.post("/generate", response_model=EmbeddingResponse)
async def generate_embeddings(request: EmbeddingRequest):
    model = request.model or settings.embedding_model
    embeddings = embedding_service.generate(request.texts)
    dimension = len(embeddings[0]) if embeddings else 0
    return EmbeddingResponse(
        embeddings=embeddings,
        dimension=dimension,
        model=model,
    )
