from fastapi import APIRouter

from app.rag.pipeline import RagPipeline
from app.schemas.requests import CodeReviewRequest, DocumentationRequest, GenerationRequest
from app.schemas.responses import GenerationResponse

router = APIRouter()
pipeline = RagPipeline()


@router.post("/chat", response_model=GenerationResponse)
async def chat_generation(request: GenerationRequest):
    if request.messages:
        prompt = "\n".join(
            f"{message.get('role', 'user')}: {message.get('content', '')}"
            for message in request.messages
        )
    else:
        prompt = request.prompt
    if not prompt:
        raise ValueError("prompt or messages is required")
    result = await pipeline.llm.generate(
        prompt=prompt,
        model=request.model,
        temperature=request.temperature,
        max_tokens=request.max_tokens,
    )
    return GenerationResponse(
        generated_text=result["generated_text"],
        model=result["model"],
        choices=result.get("choices", []),
    )


@router.post("/documentation", response_model=GenerationResponse)
async def documentation(request: DocumentationRequest):
    chunks = pipeline.retriever.retrieve(
        request.repository_id, "repository overview architecture setup usage dependencies", 30, 30
    )
    context = "\n\n".join(
        f"[File: {chunk['file_path']} | Lines: {chunk.get('start_line')}-{chunk.get('end_line')}]\n{chunk['content']}"
        for chunk in chunks[:8]
    )
    prompt = (
        f"Generate repository {request.documentation_type} documentation grounded only in this source evidence.\n"
        "If evidence is insufficient, state that explicitly and do not invent features.\n\n"
        f"{context}"
    )
    result = await pipeline.llm.generate(prompt)
    return GenerationResponse(generated_text=result["generated_text"], model=result["model"])


@router.post("/code-review", response_model=GenerationResponse)
async def code_review(request: CodeReviewRequest):
    question = request.question or "Review repository code quality, bugs, security risks, and maintainability"
    rag = await pipeline.query(
        repository_id=request.repository_id,
        project_id=request.project_id,
        question=question,
        top_k=8,
        vector_candidates=30,
        keyword_candidates=30,
    )
    if not rag["context_sufficient"]:
        return GenerationResponse(generated_text=rag["answer"], model=rag["model"])
    return GenerationResponse(
        generated_text=rag["answer"],
        model=rag["model"],
    )
