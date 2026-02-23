"""Tests for the Embedding Service (FastAPI)"""

import pytest
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)


class TestHealthEndpoint:

    def test_health_returns_200(self):
        response = client.get("/health")
        assert response.status_code == 200

    def test_health_returns_status_healthy(self):
        data = client.get("/health").json()
        assert data["status"] == "healthy"

    def test_health_returns_model_name(self):
        data = client.get("/health").json()
        assert "model" in data


class TestEmbedEndpoint:

    def test_embed_returns_200(self):
        response = client.post("/embed", json={"text": "running shoes"})
        assert response.status_code == 200

    def test_embed_returns_384_dimensions(self):
        data = client.post("/embed", json={"text": "running shoes"}).json()
        assert len(data["embedding"]) == 384

    def test_embed_returns_floats(self):
        data = client.post("/embed", json={"text": "test"}).json()
        assert all(isinstance(v, float) for v in data["embedding"])

    def test_embed_similar_texts_have_high_similarity(self):
        """Semantically similar texts should produce similar vectors."""
        import numpy as np

        r1 = client.post("/embed", json={"text": "running shoes for men"}).json()
        r2 = client.post("/embed", json={"text": "men's jogging sneakers"}).json()

        v1 = np.array(r1["embedding"])
        v2 = np.array(r2["embedding"])
        similarity = np.dot(v1, v2) / (np.linalg.norm(v1) * np.linalg.norm(v2))

        assert similarity > 0.7, f"Expected similarity > 0.7, got {similarity}"

    def test_embed_different_texts_have_low_similarity(self):
        """Unrelated texts should produce different vectors."""
        import numpy as np

        r1 = client.post("/embed", json={"text": "running shoes"}).json()
        r2 = client.post("/embed", json={"text": "kitchen blender"}).json()

        v1 = np.array(r1["embedding"])
        v2 = np.array(r2["embedding"])
        similarity = np.dot(v1, v2) / (np.linalg.norm(v1) * np.linalg.norm(v2))

        assert similarity < 0.5, f"Expected similarity < 0.5, got {similarity}"

    def test_embed_empty_text_still_returns_vector(self):
        data = client.post("/embed", json={"text": ""}).json()
        assert len(data["embedding"]) == 384

    def test_embed_long_text_returns_vector(self):
        long_text = "premium quality " * 100
        data = client.post("/embed", json={"text": long_text}).json()
        assert len(data["embedding"]) == 384

    def test_embed_missing_text_returns_422(self):
        response = client.post("/embed", json={})
        assert response.status_code == 422

    def test_embed_deterministic_output(self):
        """Same input should produce same output."""
        r1 = client.post("/embed", json={"text": "test query"}).json()
        r2 = client.post("/embed", json={"text": "test query"}).json()
        assert r1["embedding"] == r2["embedding"]
