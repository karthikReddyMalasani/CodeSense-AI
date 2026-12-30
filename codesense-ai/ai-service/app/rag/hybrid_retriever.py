from typing import Dict, List


class HybridRetriever:
    def __init__(self) -> None:
        self.repositories: Dict[str, Dict[str, dict]] = {}

    def index(self, repository_id: str, chunks: List[dict]) -> int:
        store = self.repositories.setdefault(repository_id, {})
        for chunk in chunks:
            chunk_id = chunk.get("id") or f"{chunk['file_path']}:{chunk.get('start_line')}:{chunk.get('end_line')}"
            store[chunk_id] = chunk
        return len(store)

    def retrieve(self, repository_id: str, query: str, vector_candidates: int, keyword_candidates: int) -> List[dict]:
        chunks = list(self.repositories.get(repository_id, {}).values())
        if not chunks:
            return []
        terms = {term.lower() for term in query.replace("/", " ").replace(".", " ").split() if term}
        keyword_ranked = []
        for chunk in chunks:
            searchable = (
                chunk["file_path"] + " " +
                chunk.get("symbol_name", "") + " " +
                chunk["content"]
            ).lower()
            score = sum(1 for term in terms if term in searchable)
            if score:
                keyword_ranked.append((score, chunk))
        keyword_ranked.sort(key=lambda item: item[0], reverse=True)

        limit = max(vector_candidates, keyword_candidates)
        merged: Dict[str, dict] = {}
        for _, chunk in keyword_ranked[:limit]:
            key = chunk.get("id") or f"{chunk['file_path']}:{chunk.get('start_line')}:{chunk.get('end_line')}"
            merged[key] = chunk
        return list(merged.values())
