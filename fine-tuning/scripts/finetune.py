import csv, sys, os, json, numpy as np
csv.field_size_limit(sys.maxsize)
from sentence_transformers import SentenceTransformer, InputExample, losses
from torch.utils.data import DataLoader

BASE = os.path.dirname(__file__)
PAIRS_PATH = os.path.join(BASE, "..", "data", "training_pairs.json")
CSV_PATH = os.path.join(BASE, "..", "..", "data-pipeline", "data", "amazon-products.csv")
MODEL_OUT = os.path.join(BASE, "..", "models", "finetuned-ecommerce")
RESULTS_OUT = os.path.join(BASE, "..", "data", "evaluation_results.json")

QUERIES = ["running shoes for men", "wireless noise cancelling headphones",
           "comfortable office chair", "kitchen tools for cutting",
           "everyday carry gear", "laptop backpack for travel",
           "kids toys for outdoors", "skincare products for dry skin",
           "minimalist wallet", "waterproof hiking boots"]
STOPWORDS = {"for", "the", "a", "an", "of", "and", "in", "to"}


def load_products():
    products = []
    with open(CSV_PATH) as f:
        for row in csv.DictReader(f):
            if row.get("title"):
                products.append({"title": row["title"],
                                 "text": f"{row.get('title','')} {row.get('brand','')} {row.get('description','')} {row.get('categories','')}"})
    return products


def evaluate(model, products, k=5):
    embeddings = model.encode([p["text"] for p in products], show_progress_bar=False)
    hits, mrr = 0, 0.0
    details = []
    for q in QUERIES:
        qe = model.encode(q)
        sims = np.dot(embeddings, qe) / (np.linalg.norm(embeddings, axis=1) * np.linalg.norm(qe))
        top = np.argsort(sims)[::-1][:k]
        results = [(products[i]["title"], float(sims[i])) for i in top]
        qwords = set(q.lower().split()) - STOPWORDS
        rank = next((r for r, (t, _) in enumerate(results, 1) if qwords & (set(t.lower().split()) - STOPWORDS)), None)
        if rank: hits += 1; mrr += 1.0 / rank
        details.append({"query": q, "top": results, "rank": rank})
    return hits / len(QUERIES), mrr / len(QUERIES), details


def main():
    pairs = json.load(open(PAIRS_PATH))
    products = load_products()
    model = SentenceTransformer("all-MiniLM-L6-v2")

    print("=== BASE MODEL ===")
    b_hr, b_mrr, b_det = evaluate(model, products)
    print(f"Hit Rate@5: {b_hr:.2%}  |  MRR@5: {b_mrr:.4f}\n")

    # Fine-tune
    examples = [InputExample(texts=[p["query"], p["positive"]]) for p in pairs]
    model.fit(
        train_objectives=[(DataLoader(examples, shuffle=True, batch_size=16),
                           losses.MultipleNegativesRankingLoss(model))],
        epochs=3, warmup_steps=100, show_progress_bar=True)

    os.makedirs(MODEL_OUT, exist_ok=True)
    model.save(MODEL_OUT)

    print("\n=== FINE-TUNED MODEL ===")
    ft_hr, ft_mrr, ft_det = evaluate(SentenceTransformer(MODEL_OUT), products)
    print(f"Hit Rate@5: {ft_hr:.2%}  |  MRR@5: {ft_mrr:.4f}\n")

    print(f"{'Metric':<15} {'Base':>8} {'Tuned':>8} {'Change':>8}")
    print("-" * 42)
    print(f"{'Hit Rate@5':<15} {b_hr:>7.2%} {ft_hr:>7.2%} {ft_hr-b_hr:>+7.2%}")
    print(f"{'MRR@5':<15} {b_mrr:>8.4f} {ft_mrr:>8.4f} {ft_mrr-b_mrr:>+8.4f}")

    print(f"\n{'Query':<40} {'Base':>8} {'Tuned':>8}")
    print("-" * 58)
    for b, f in zip(b_det, ft_det):
        print(f"{b['query']:<40} {b['top'][0][1]:>8.4f} {f['top'][0][1]:>8.4f}")

    json.dump({"base": {"hit_rate": b_hr, "mrr": b_mrr},
               "finetuned": {"hit_rate": ft_hr, "mrr": ft_mrr}}, open(RESULTS_OUT, "w"), indent=2)
    print(f"\nSaved to {RESULTS_OUT}")


if __name__ == "__main__":
    main()