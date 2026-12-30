import logging
from typing import Dict, List, Optional

import httpx

from app.config import settings

logger = logging.getLogger(__name__)


class LlmService:
    async def generate(
        self,
        prompt: str,
        model: Optional[str] = None,
        temperature: float = 0.1,
        max_tokens: int = 1024,
    ) -> Dict:
        provider = settings.llm_provider.lower()
        if provider in {"qwen", "ollama"}:
            try:
                return await self._ollama(prompt, model, temperature, max_tokens)
            except Exception as ollama_error:
                logger.warning("Ollama/Qwen provider failed: %s", ollama_error)
        if provider in {"qwen", "groq"} and settings.groq_api_key:
            try:
                return await self._groq(prompt, model, temperature, max_tokens)
            except Exception as groq_error:
                logger.warning("Groq fallback failed: %s", groq_error)
        raise RuntimeError("No configured AI generation provider is available")

    async def _ollama(self, prompt, model, temperature, max_tokens) -> Dict:
        selected_model = model or (
            settings.ollama_model
            if settings.llm_provider.lower() == "ollama"
            else settings.llm_model
        )
        async with httpx.AsyncClient(timeout=settings.timeout_seconds) as client:
            response = await client.post(
                settings.ollama_endpoint.rstrip("/") + "/api/chat",
                json={
                    "model": selected_model,
                    "stream": False,
                    "messages": [{"role": "user", "content": prompt}],
                    "options": {"temperature": temperature, "num_predict": max_tokens},
                },
            )
            response.raise_for_status()
            data = response.json()
            text = data.get("message", {}).get("content", "")
            if not text:
                raise RuntimeError("Ollama returned an empty response")
            return {"generated_text": text.strip(), "model": selected_model}

    async def _groq(self, prompt, model, temperature, max_tokens) -> Dict:
        selected_model = model or settings.groq_model
        async with httpx.AsyncClient(timeout=settings.timeout_seconds) as client:
            response = await client.post(
                "https://api.groq.com/openai/v1/chat/completions",
                headers={"Authorization": f"Bearer {settings.groq_api_key}"},
                json={
                    "model": selected_model,
                    "messages": [{"role": "user", "content": prompt}],
                    "temperature": temperature,
                    "max_tokens": max_tokens,
                },
            )
            response.raise_for_status()
            data = response.json()
            choices = data.get("choices") or []
            if not choices:
                raise RuntimeError("Groq returned an empty response")
            text = choices[0].get("message", {}).get("content", "")
            if not text:
                raise RuntimeError("Groq returned blank content")
            return {"generated_text": text.strip(), "model": selected_model, "choices": choices}
