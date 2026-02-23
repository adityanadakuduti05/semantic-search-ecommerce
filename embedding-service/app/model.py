import logging
from sentence_transformers import SentenceTransformer
from app.config import settings

logger = logging.getLogger(__name__)


class EmbeddingModel:
    """Loads the model once and provides methods to generate embeddings."""

    def __init__(self):
        self.model = None

    def load(self):
        logger.info(f"Loading model: {settings.model_name}")
        self.model = SentenceTransformer(settings.model_name)
        logger.info("Model loaded successfully")

    def encode(self, text: str) -> list[float]:
        vector = self.model.encode(text)
        return vector.tolist()

    def encode_batch(self, texts: list[str]) -> list[list[float]]:
        vectors = self.model.encode(texts, batch_size=settings.batch_size)
        return vectors.tolist()


embedding_model = EmbeddingModel()