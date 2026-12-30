import os


class Settings:
    llm_provider: str = os.getenv("LLM_PROVIDER", "qwen")
    llm_model: str = os.getenv("LLM_MODEL", "Qwen/Qwen2.5-Coder-7B-Instruct")
    llm_endpoint: str = os.getenv("LLM_ENDPOINT", "")
    hf_token: str = os.getenv("HF_TOKEN", "")
    groq_api_key: str = os.getenv("GROQ_API_KEY", "")
    groq_model: str = os.getenv("GROQ_MODEL", "llama-3.3-70b-versatile")
    embedding_model: str = os.getenv("EMBEDDING_MODEL", "BAAI/bge-m3")
    reranker_model: str = os.getenv("RERANKER_MODEL", "BAAI/bge-reranker-v2-m3")
    reranker_enabled: bool = os.getenv("RERANKER_ENABLED", "false").lower() == "true"
    ollama_endpoint: str = os.getenv("OLLAMA_ENDPOINT", "http://localhost:11434")
    ollama_model: str = os.getenv("OLLAMA_MODEL", "qwen2.5-coder")
    timeout_seconds: float = float(os.getenv("AI_SERVICE_TIMEOUT_SECONDS", "120"))
    database_url: str = os.getenv("DATABASE_URL", "")


settings = Settings()
