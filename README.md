# Semantic Search for E-Commerce

A search engine that understands what you mean, not just what you type. Searching "comfortable shoes for jogging" returns running shoes — even if no product contains the word "jogging."

## How It Works

```
"running shoes for men"
         │
         ▼
┌─────────────────┐       ┌──────────────────┐       ┌────────────────┐
│  Search API     │──────▶│ Embedding Service │       │   OpenSearch   │
│  Java/Spring    │       │ Python/FastAPI    │       │  Vector DB     │
│  Boot (8080)    │       │ (8000)            │       │  (9200)        │
│                 │       │                   │       │                │
│  Receives query │       │ Converts text to  │       │ Stores 1,000   │
│  Returns ranked │◀──────│ a 384-dimensional │──────▶│ products with  │
│  results        │       │ vector            │       │ pre-computed   │
│                 │       │                   │       │ vectors        │
└─────────────────┘       └──────────────────┘       └────────────────┘
                                                              │
                                                              ▼
                                                     Finds most similar
                                                     vectors using kNN
                                                     + cosine similarity
```

**Step by step:**

1. You send a search query to the Spring Boot API
2. The API forwards the query to the Embedding Service, which converts it into 384 numbers (a vector) using the `all-MiniLM-L6-v2` model
3. OpenSearch compares this vector against all 1,000 stored product vectors using cosine similarity
4. Products are ranked by similarity score (1.0 = perfect match) and returned

This is **semantic search** — it matches meaning, not keywords.

## Live Demo

**Base URL:** `http://semantic-search-alb-1854221414.us-east-1.elb.amazonaws.com`

**Swagger UI:** [http://semantic-search-alb-1854221414.us-east-1.elb.amazonaws.com/swagger-ui.html](http://semantic-search-alb-1854221414.us-east-1.elb.amazonaws.com/swagger-ui.html)

**Try it:**
```bash
curl -X POST http://semantic-search-alb-1854221414.us-east-1.elb.amazonaws.com/api/v1/search \
  -H "Content-Type: application/json" \
  -d '{"query": "running shoes for men", "topK": 5}'
```

**Sample response:**
```json
{
  "results": [
    {
      "title": "adidas Men's Ultraboost Running Shoe",
      "brand": "adidas",
      "score": 0.86,
      "availability": "Only 1 left in stock"
    },
    {
      "title": "Under Armour Men's Charged Assert 9 Running Shoe",
      "brand": "Under Armour",
      "score": 0.80
    }
  ],
  "total": 5,
  "queryTime": "120ms"
}
```

## Tech Stack

| Component | Technology | Purpose |
|-----------|-----------|---------|
| Search API | Java 17 + Spring Boot 3.2 | REST endpoint for vector search |
| Embedding Service | Python 3.11 + FastAPI | Converts text → 384-dim vectors |
| ML Model | all-MiniLM-L6-v2 | Sentence transformer from Hugging Face |
| Vector Database | OpenSearch 2.11 | kNN search with cosine similarity |
| Infrastructure | AWS ECS Fargate + Terraform | Serverless container deployment |
| Containerization | Docker + Docker Compose | Local and cloud deployment |

## Run Locally

```bash
git clone https://github.com/YOUR_USERNAME/semantic-search-ecommerce.git
cd semantic-search-ecommerce

# Start all services
docker compose up -d --build

# Load product data
cd data-pipeline
python3 -m venv venv && source venv/bin/activate
pip install -r requirements.txt
cd scripts && python3 download_dataset.py && python3 ingest.py
```

Open http://localhost:8080/swagger-ui.html to test.

## AWS Deployment

Both services run on **ECS Fargate** (serverless containers) behind an **Application Load Balancer**. OpenSearch runs as a managed **AWS OpenSearch Service** domain. All infrastructure is defined in Terraform.

```bash
cd infrastructure
./deploy.sh          # Creates VPC, ECS cluster, ALB, OpenSearch (~15 min)

# After deploy, ingest data through the API
export EMBEDDING_URL=$(cd terraform && terraform output -raw alb_url)
cd ../data-pipeline/scripts && python3 ingest_cloud.py
```

To tear down and stop charges: `cd infrastructure/terraform && terraform destroy -auto-approve`

## Fine-Tuning

The base model was fine-tuned on e-commerce search patterns to improve relevance.

**What it does:** Generates query→product training pairs (e.g., "everyday carry" → wallets, knives, flashlights) and trains the model to better understand shopping intent using `MultipleNegativesRankingLoss`.

**Metrics measured:** Hit Rate@5 and MRR@5 (Mean Reciprocal Rank) — comparing base model vs fine-tuned model on 10 test queries.

```bash
cd fine-tuning
python3 -m venv venv && source venv/bin/activate
pip install sentence-transformers numpy
cd scripts && python3 generate_training_data.py && python3 finetune.py
```


```

## Design Decisions 

**Why all-MiniLM-L6-v2?** — 384 dimensions, 80MB, runs on CPU. Best balance of quality and speed for this dataset size.

**Why separate embedding service?** — The ML model requires Python. The search API requires Java (project requirement). Microservice split keeps them independently scalable.

**Why OpenSearch?** — Open source, AWS-native (maps to managed Amazon OpenSearch Service), supports both vector search and traditional filters.

**Why cosine similarity?** — Measures the angle between vectors regardless of magnitude. Standard metric for sentence-transformer embeddings.

## Dataset

[Amazon Products Dataset](https://github.com/luminati-io/eCommerce-dataset-samples) — 1,000 products across shoes, electronics, kitchen, and more.