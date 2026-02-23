import logging
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from app.config import settings
from app.model import embedding_model

logging.basicConfig(level="INFO")
logger = logging.getLogger(__name__)

app = FastAPI(
    title="Embedding Service",
    description="Converts text into vector embeddings",
    version="1.0.0"
)


class EmbedRequest(BaseModel):
    text: str


class EmbedBatchRequest(BaseModel):
    texts: list[str]


class EmbedResponse(BaseModel):
    embedding: list[float]
    dimension: int


class EmbedBatchResponse(BaseModel):
    embeddings: list[list[float]]
    dimension: int


@app.on_event("startup")
async def startup():
    logger.info("Starting embedding service...")
    embedding_model.load()


@app.get("/health")
async def health():
    return {"status": "healthy", "model": settings.model_name}


@app.post("/embed", response_model=EmbedResponse)
async def embed(request: EmbedRequest):
    if not request.text.strip():
        raise HTTPException(status_code=400, detail="Text cannot be empty")
    vector = embedding_model.encode(request.text)
    return EmbedResponse(embedding=vector, dimension=len(vector))


@app.post("/embed/batch", response_model=EmbedBatchResponse)
async def embed_batch(request: EmbedBatchRequest):
    if not request.texts:
        raise HTTPException(status_code=400, detail="Texts list cannot be empty")
    vectors = embedding_model.encode_batch(request.texts)
    return EmbedBatchResponse(embeddings=vectors, dimension=len(vectors[0]))