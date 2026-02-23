import os
import urllib.request

DATA_DIR = os.path.join(os.path.dirname(__file__), "..", "data")
CSV_URL = "https://raw.githubusercontent.com/luminati-io/eCommerce-dataset-samples/main/amazon-products.csv"
CSV_PATH = os.path.join(DATA_DIR, "amazon-products.csv")


def download():
    os.makedirs(DATA_DIR, exist_ok=True)

    if os.path.exists(CSV_PATH):
        print(f"Dataset already exists at {CSV_PATH}")
        return CSV_PATH

    print(f"Downloading dataset from {CSV_URL}...")
    urllib.request.urlretrieve(CSV_URL, CSV_PATH)
    print(f"Downloaded to {CSV_PATH}")
    return CSV_PATH


if __name__ == "__main__":
    download()