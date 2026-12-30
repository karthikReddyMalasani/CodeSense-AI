import hashlib
from typing import Iterable, List


def _line_count(text: str) -> int:
    return len(text.splitlines())


def chunk_source_files(files: Iterable[dict], chunk_size: int = 1000, overlap: int = 200) -> List[dict]:
    chunks: List[dict] = []
    for file in files:
        content = file.get("content") or ""
        if not content.strip():
            continue
        lines = content.splitlines()
        lines_per_chunk = max(20, chunk_size // max(1, len(content) // max(1, len(lines))))
        overlap_lines = max(0, overlap // max(1, len(content) // max(1, len(lines))))
        start = 0
        while start < len(lines):
            end = min(len(lines), start + lines_per_chunk)
            chunk_content = "\n".join(lines[start:end]).strip()
            if chunk_content:
                chunk_hash = hashlib.sha256(chunk_content.encode("utf-8")).hexdigest()
                chunks.append({
                    "repository_id": file["repository_id"],
                    "file_path": file["file_path"],
                    "content": chunk_content,
                    "start_line": start + 1,
                    "end_line": end,
                    "metadata": {"content_hash": chunk_hash},
                })
            if end >= len(lines):
                break
            start = max(start + 1, end - overlap_lines)
    return chunks
