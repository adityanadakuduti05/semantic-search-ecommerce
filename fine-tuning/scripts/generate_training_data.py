import csv
import sys
csv.field_size_limit(sys.maxsize)
import os
import json
import random
random.seed(42)

CSV_PATH = os.path.join(os.path.dirname(__file__),
                        "..", "..", "data-pipeline", "data", "amazon-products.csv")
OUTPUT_PATH = os.path.join(os.path.dirname(__file__),
                           "..", "data", "training_pairs.json")


def generate_training_data():
    """
    Generate query-product pairs for fine-tuning.

    Strategy: For each product, create realistic search queries
    that a customer might type to find that product.
    """
    products = []
    with open(CSV_PATH, "r") as f:
        reader = csv.DictReader(f)
        for row in reader:
            if row.get("title") and row.get("categories"):
                products.append(row)

    training_pairs = []

    for product in products:
        title = product.get("title", "")
        brand = product.get("brand", "")
        categories = product.get("categories", "")
        description = product.get("description", "")

        # Full product text (what we embed)
        product_text = f"{title} {brand} {description} {categories}"

        # Generate different types of queries a customer might search

        # Type 1: Short category search
        # "running shoes" from "adidas Men's Ultraboost Running Shoe"
        cats = categories.replace("[", "").replace("]", "").replace('"', "")
        cat_list = [c.strip() for c in cats.split(",") if c.strip()]
        if len(cat_list) >= 2:
            query = f"{cat_list[-1]} {cat_list[-2]}".lower()
            training_pairs.append({
                "query": query,
                "positive": product_text,
                "type": "category"
            })

        # Type 2: Brand + category search
        # "adidas running shoes"
        if brand and len(cat_list) >= 1:
            query = f"{brand} {cat_list[-1]}".lower()
            training_pairs.append({
                "query": query,
                "positive": product_text,
                "type": "brand_category"
            })

        # Type 3: Natural language search
        # "comfortable shoes for running"
        if "shoe" in title.lower() or "sneaker" in title.lower():
            query = "comfortable shoes for everyday use"
            training_pairs.append({
                "query": query,
                "positive": product_text,
                "type": "natural"
            })
        elif "headphone" in title.lower() or "earbud" in title.lower():
            query = "wireless headphones for music"
            training_pairs.append({
                "query": query,
                "positive": product_text,
                "type": "natural"
            })
        elif "knife" in title.lower() or "kitchen" in title.lower():
            query = "kitchen tools for cooking"
            training_pairs.append({
                "query": query,
                "positive": product_text,
                "type": "natural"
            })

        # Type 4: Problem-based search
        # "back pain office chair"
        if "chair" in title.lower():
            query = "comfortable chair for long hours"
            training_pairs.append({
                "query": query,
                "positive": product_text,
                "type": "problem"
            })

    # Shuffle and save
    random.shuffle(training_pairs)

    os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)
    with open(OUTPUT_PATH, "w") as f:
        json.dump(training_pairs, f, indent=2)

    print(f"Generated {len(training_pairs)} training pairs")
    print(f"Saved to {OUTPUT_PATH}")

    # Show some examples
    print("\nSample pairs:")
    for pair in training_pairs[:3]:
        print(f"  Query: {pair['query']}")
        print(f"  Product: {pair['positive'][:80]}...")
        print()


if __name__ == "__main__":
    generate_training_data()