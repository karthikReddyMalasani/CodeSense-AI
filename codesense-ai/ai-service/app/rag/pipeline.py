from typing import Dict, List

from app.rag.hybrid_retriever import HybridRetriever
from app.services.llm_service import LlmService
from app.services.reranking_service import RerankingService


class RagPipeline:
    def __init__(self) -> None:
        self.retriever = HybridRetriever()
        self.reranker = RerankingService()
        self.llm = LlmService()

    async def query(
        self,
        repository_id: str,
        project_id: str,
        question: str,
        top_k: int,
        vector_candidates: int,
        keyword_candidates: int,
    ) -> Dict:
        candidates = self.retriever.retrieve(
            repository_id, question, vector_candidates, keyword_candidates
        )
        selected = self.reranker.rerank(question, candidates, top_k)

        if not selected:
            return {
                "answer": (
                    "I could not answer from the retrieved repository context because no "
                    "indexed source chunks matched this repository. Re-index the repository "
                    "and include relevant files before asking again."
                ),
                "sources": [],
                "model": "none",
                "context_sufficient": False,
            }

        context_parts = []
        sources = []
        for chunk in selected:
            start = chunk.get("start_line")
            end = chunk.get("end_line")
            context_parts.append(
                f"[File: {chunk['file_path']} | Lines: {start or '?'}-{end or '?'}]\n"
                f"{chunk['content']}"
            )
            sources.append({
                "file_path": chunk["file_path"],
                "start_line": start,
                "end_line": end,
                "symbol_name": chunk.get("symbol_name"),
            })

        prompt = (
            "Answer the repository question using only the evidence below. "
            "Every factual claim must cite a file and available line numbers. "
            "If the evidence is insufficient, state that clearly; do not guess.\n\n"
            f"Repository evidence:\n\n{chr(10).join(context_parts)}\n\n"
            f"Question: {question}\n"
        )
        generated = await self.llm.generate(prompt)
        return {
            "answer": generated["generated_text"],
            "sources": sources,
            "model": generated["model"],
            "context_sufficient": True,
        }
