#!/usr/bin/env bash
set -euo pipefail

APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$APP_DIR"

echo "==> [1/5] Checking Swap (recommended for 2GB RAM servers)..."
if [ "$(swapon --show | wc -l)" -le 0 ]; then
  MEM_MB="$(free -m | awk '/^Mem:/{print $2}')"
  if [ "$MEM_MB" -lt 3800 ]; then
    echo "    Detected ${MEM_MB}MB RAM without swap. Creating 2G swapfile..."
    sudo fallocate -l 2G /swapfile || sudo dd if=/dev/zero of=/swapfile bs=1M count=2048
    sudo chmod 600 /swapfile
    sudo mkswap /swapfile
    sudo swapon /swapfile
    if ! grep -q '^/swapfile ' /etc/fstab; then
      echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab >/dev/null
    fi
  fi
fi

echo "==> [2/5] Installing Docker & Compose plugin if needed..."
if ! command -v docker >/dev/null 2>&1; then
  curl -fsSL https://get.docker.com | sudo bash -s -- --mirror Aliyun
  sudo systemctl enable --now docker
fi

if [ ! -f /etc/docker/daemon.json ]; then
  echo "    Configuring Docker registry mirrors for mainland China..."
  sudo mkdir -p /etc/docker
  sudo tee /etc/docker/daemon.json >/dev/null <<'EOF'
{
  "registry-mirrors": [
    "https://docker.m.daocloud.io",
    "https://docker.1ms.run",
    "https://hub-mirror.c.163.com"
  ],
  "log-driver": "json-file",
  "log-opts": {
    "max-size": "10m",
    "max-file": "3"
  }
}
EOF
  sudo systemctl daemon-reload
  sudo systemctl restart docker
fi

echo "==> [3/5] Preparing production .env (never overwrites existing .env)..."
if [ ! -f .env ]; then
  PUBLIC_IP="${SERVER_IP:-$(curl -fsSL --max-time 5 http://100.100.100.200/latest/meta-data/eipv4 2>/dev/null || curl -fsSL --max-time 5 https://ifconfig.me 2>/dev/null || echo localhost)}"
  MYSQL_PW="$(openssl rand -hex 16)"
  MYSQL_ROOT_PW="$(openssl rand -hex 20)"
  JWT_KEY="$(openssl rand -base64 48 | tr -d '\n')"
  cat > .env <<EOF
HTTP_PORT=80
MYSQL_DATABASE=pet_service
MYSQL_USER=pet_service_app
MYSQL_PASSWORD=${MYSQL_PW}
MYSQL_ROOT_PASSWORD=${MYSQL_ROOT_PW}
JWT_SECRET=${JWT_KEY}
CORS_ALLOWED_ORIGINS=http://${PUBLIC_IP}
DEEPSEEK_API_KEY=${DEEPSEEK_API_KEY:-}
DEEPSEEK_API_URL=https://api.deepseek.com/chat/completions
DEEPSEEK_MODEL=deepseek-chat
NPM_REGISTRY=https://registry.npmmirror.com
EOF
  chmod 600 .env
  echo "    Created .env with random passwords and CORS_ALLOWED_ORIGINS=http://${PUBLIC_IP}"
  echo "    Tip: Edit .env later to add DEEPSEEK_API_KEY if you want the AI butler enabled."
else
  echo "    Existing .env found, keeping it untouched."
fi

echo "==> [4/5] Building & starting production containers..."
if sudo docker compose version >/dev/null 2>&1; then
  sudo docker compose -f docker-compose.prod.yml up -d --build
else
  sudo docker-compose -f docker-compose.prod.yml up -d --build
fi

echo "==> [5/5] Verifying gateway & API health..."
for i in $(seq 1 15); do
  if curl -fsS http://127.0.0.1/health >/dev/null 2>&1 && curl -fsS http://127.0.0.1/api/health >/dev/null 2>&1; then
    echo "    Health checks PASSED!"
    sudo docker compose -f docker-compose.prod.yml ps
    exit 0
  fi
  sleep 2
done

echo "    Warning: Services did not pass health check within 30s. Recent logs:"
sudo docker compose -f docker-compose.prod.yml ps
sudo docker compose -f docker-compose.prod.yml logs --tail=40 backend
exit 1
