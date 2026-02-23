import csv, sys, os, requests, json
csv.field_size_limit(sys.maxsize)

ALB_URL = os.environ.get("EMBEDDING_URL", "")
CSV_PATH = os.path.join(os.path.dirname(__file__), "..", "data", "amazon-products.csv")

if not ALB_URL:
    print("Run: export EMBEDDING_URL=$(cd infrastructure/terraform && terraform output -raw alb_url)")
    sys.exit(1)

FIELDS = ["asin","title","brand","description","categories",
          "final_price","rating","reviews_count","availability","image_url","url"]

products = []
with open(CSV_PATH) as f:
    for row in csv.DictReader(f):
        if not row.get("title"): continue
        products.append({k: row.get(k, "") for k in FIELDS})

# Send in batches of 20
BATCH = 20
for i in range(0, len(products), BATCH):
    batch = products[i:i+BATCH]
    resp = requests.post(f"{ALB_URL}/api/v1/ingest",
                         json=batch, headers={"Content-Type": "application/json"}, timeout=120)
    result = resp.json()
    print(f"  Batch {i//BATCH + 1}: indexed {result.get('indexed', 0)} products")

print(f"Done. Total: {len(products)} products.")