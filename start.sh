#!/bin/bash

set -e

docker compose down

echo "Starting infrastructure with Docker Compose..."
docker compose up -d

echo "Waiting for Ollama to be ready..."
until curl --noproxy localhost -sf http://localhost:11434/api/version &>/dev/null; do
  sleep 2
done

if docker exec agent-ollama ollama list 2>/dev/null | grep -q "qwen2.5:3b"; then
  echo "Model qwen2.5:3b is already available, skipping pull."
else
  echo "Pulling qwen2.5:3b model (this may take a while on first run)..."
  docker exec agent-ollama ollama pull qwen2.5:3b
fi

