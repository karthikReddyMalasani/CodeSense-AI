import logging
from typing import List

from app.config import settings

logger = logging.getLogger(__name__)


class BgeM3EmbeddingService:
    def __init__(self) -> None:
        self._model = None

    def _load(self):
        if self._model is None:
            try:
                from sentence_transformers import SentenceTransformer
            except ImportError as exc:
                raise RuntimeError(
                    "sentence-transformers is required for BGE-M3 embeddings"
                ) from exc
            self._model = SentenceTransformer(settings.embedding_model)
        return self._model

    def generate(self, texts: List[str]) -> List[List[float]]:
        if not texts:
            return []
        vectors = self._load().encode(texts, normalize_embeddings=True).tolist()
        return vectors
