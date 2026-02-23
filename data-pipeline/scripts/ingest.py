import os
import csv
import sys
import json
import logging
import requests
from tqdm import tqdm
from opensearchpy import OpenSearch

# Increase CSV field size limit (some descriptions are very long)
csv.field_size_limit(sys.maxsize)

# Logging
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

# Configuration
EMBEDDING_SERVICE_URL = "http://localhost:8000"
OPENSEARCH_HOST = "localhost"
OPENSEARCH_PORT = 9200
INDEX_NAME = "products"
CSV_PATH = os.path.join(os.path.dirname(__file__), "..", "data", "amazon-products.csv")

# Fields to combine for embedding
EMBED_FIELDS = ["title", "brand", "description", "categories"]

# Fields to store in OpenSearch
STORE_FIELDS = [
    "asin", "title", "brand", "description", "categories",
    "final_price", "currency", "rating", "reviews_count",
    "availability", "image_url", "url"
]


def connect_opensearch():
    """Connect to OpenSearch."""
    client = OpenSearch(
        hosts=[{"host": OPENSEARCH_HOST, "port": OPENSEARCH_PORT}],
        use_ssl=False
    )
    logger.info(f"Connected to OpenSearch at {OPENSEARCH_HOST}:{OPENSEARCH_PORT}")
    return client


def get_embedding(text):
    """Call the embedding service to convert text into a vector."""
    response = requests.post(
        f"{EMBEDDING_SERVICE_URL}/embed",
        json={"text": text}
    )
    response.raise_for_status()
    return response.json()["embedding"]


def build_embed_text(row):
    """Combine text fields into one string for embedding."""
    parts = []
    for field in EMBED_FIELDS:
        value = row.get(field, "")
        if value and value != "null":
            # Clean up categories field (remove brackets and quotes)
            value = value.replace("[", "").replace("]", "").replace('"', "")
            parts.append(value)
    return " ".join(parts)


def build_document(row, embedding):
    """Build the OpenSearch document from CSV row + embedding vector."""
    doc = {}
    for field in STORE_FIELDS:
        value = row.get(field, "")

        # Convert numeric fields
        if field == "final_price":
            try:
                value = float(value.replace('"', '')) if value and value != "null" else 0.0
            except ValueError:
                value = 0.0
        elif field == "rating":
            try:
                value = float(value) if value and value != "null" else 0.0
            except ValueError:
                value = 0.0
        elif field == "reviews_count":
            try:
                value = int(value) if value and value != "null" else 0
            except ValueError:
                value = 0
        elif value == "null":
            value = ""

        doc[field] = value

    # Add the embedding vector
    doc["embedding"] = embedding
    return doc


def ingest():
    """Main ingestion pipeline."""
    client = connect_opensearch()

    # Count total rows for progress bar
    with open(CSV_PATH, "r") as f:
        total = sum(1 for _ in f) - 1  # minus header row

    logger.info(f"Starting ingestion of {total} products...")

    success_count = 0
    error_count = 0

    with open(CSV_PATH, "r") as f:
        reader = csv.DictReader(f)

        for row in tqdm(reader, total=total, desc="Ingesting products"):
            try:
                # Step 1: Combine text fields
                embed_text = build_embed_text(row)

                if not embed_text.strip():
                    logger.warning(f"Skipping {row.get('asin', 'unknown')} — no text to embed")
                    error_count += 1
                    continue

                # Step 2: Get embedding from FastAPI service
                embedding = get_embedding(embed_text)

                # Step 3: Build the document
                document = build_document(row, embedding)

                # Step 4: Store in OpenSearch
                client.index(
                    index=INDEX_NAME,
                    id=row["asin"],
                    body=document
                )

                success_count += 1

            except Exception as e:
                logger.error(f"Error processing {row.get('asin', 'unknown')}: {e}")
                error_count += 1

    logger.info(f"Ingestion complete! Success: {success_count}, Errors: {error_count}")


if __name__ == "__main__":
    ingest()
