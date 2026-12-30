import logging
from typing import List, Sequence

from app.config import settings

logger = logging.getLogger(__name__)


class RerankingService:
    def __init__(self) -> None:
        self._model = None

    def rerank(self, query: str, chunks: Sequence[dict], top_k: int) -> List[dict]:
        if not settings.reranker_enabled or not chunks:
            return list(chunks[:top_k])
        try:
            from sentence_transformers import CrossEncoder
            if self._model is None:
                self._model = CrossEncoder(settings.reranker_model)
            pairs = [(query, chunk["content"]) for chunk in chunks]
            scores = self._model.predict(pairs)
            ranked = sorted(
                zip(chunks, scores),
                key=lambda item: float(item[1]),
                reverse=True,
            )
            return [chunk for chunk, _ in ranked[:top_k]]
        except Exception as exc:
            logger.warning("Reranker unavailable; using retrieval order: %s", exc)
            return list(chunks[:top_k])
