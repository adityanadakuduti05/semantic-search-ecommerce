output "alb_url" {
  value = "http://${aws_lb.main.dns_name}"
}

output "opensearch_endpoint" {
  value = aws_opensearch_domain.main.endpoint
}

output "ecr_embedding_url" {
  value = aws_ecr_repository.embedding.repository_url
}

output "ecr_search_api_url" {
  value = aws_ecr_repository.search_api.repository_url
}