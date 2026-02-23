#!/bin/bash
set -e

REGION="us-east-1"
ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
PROJECT="semantic-search"

echo "===== Step 1: Create AWS Infrastructure ====="
cd terraform
terraform init
terraform apply -auto-approve
ECR_EMBEDDING=$(terraform output -raw ecr_embedding_url)
ECR_SEARCH_API=$(terraform output -raw ecr_search_api_url)
ALB_URL=$(terraform output -raw alb_url)
cd ..

echo "===== Step 2: Login to ECR ====="
aws ecr get-login-password --region $REGION | docker login --username AWS --password-stdin $ACCOUNT_ID.dkr.ecr.$REGION.amazonaws.com

echo "===== Step 3: Build & Push Embedding Service ====="
cd ../embedding-service
docker build --platform linux/amd64 -t $ECR_EMBEDDING:latest .
docker push $ECR_EMBEDDING:latest

echo "===== Step 4: Build & Push Search API ====="
cd ../search-api
docker build --platform linux/amd64 -t $ECR_SEARCH_API:latest .
docker push $ECR_SEARCH_API:latest

echo "===== Step 5: Restart ECS Services ====="
aws ecs update-service --cluster $PROJECT-cluster --service $PROJECT-embedding --force-new-deployment --region $REGION
aws ecs update-service --cluster $PROJECT-cluster --service $PROJECT-search-api --force-new-deployment --region $REGION

echo ""
echo "===== DEPLOYMENT COMPLETE ====="
echo "Your live URL: $ALB_URL"
echo ""
echo "Wait 5-10 min for services to start, then ingest data."