#!/usr/bin/env bash
# =========================================================================
# Plus One Club — GCE e2-micro (Debian 12) 開機自動初始化腳本
# 功能：
#   1. 建立 2GB Swap（防止 1GB RAM 的 e2-micro 在啟動容器時 OOM）
#   2. 安裝官方 Docker Engine 與 Docker Compose v2 Plugin
#   3. 建立 /opt/plus-one-club 部署目錄與初次自動產生強隨機 .env.prod
#
# ⚠️ VM 初始化完成後，請透過 IAP SSH 連線 VM 並更新 /opt/plus-one-club/.env.prod 中
#    標記【<請更新>】的兩個欄位：CORS_ALLOWED_ORIGINS 與 CLOUDFLARE_TUNNEL_TOKEN
# =========================================================================
set -euo pipefail

APP_DIR="/opt/plus-one-club"

# 1. 建立 2GB Swap 空間（若尚未建立）
if [ ! -f /swapfile ]; then
  fallocate -l 2G /swapfile
  chmod 600 /swapfile
  mkswap /swapfile
  swapon /swapfile
  if ! grep -q '^/swapfile ' /etc/fstab; then
    echo '/swapfile none swap sw 0 0' >> /etc/fstab
  fi
  sysctl -w vm.swappiness=20 || true
  echo 'vm.swappiness=20' > /etc/sysctl.d/99-plus-one-club-swap.conf
fi

# 2. 安裝官方 Docker Engine 與 Docker Compose Plugin（若尚未安裝）
if ! command -v docker >/dev/null 2>&1; then
  export DEBIAN_FRONTEND=noninteractive
  apt-get update -y
  apt-get install -y ca-certificates curl gnupg openssl
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/debian/gpg | gpg --dearmor -o /etc/apt/keyrings/docker.gpg
  chmod a+r /etc/apt/keyrings/docker.gpg
  echo \
    "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/debian \
    $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
    > /etc/apt/sources.list.d/docker.list
  apt-get update -y
  apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
  systemctl enable docker
  systemctl start docker
fi

# 3. 準備部署目錄
mkdir -p "${APP_DIR}/docker" "${APP_DIR}/backups"
chmod 755 "${APP_DIR}" "${APP_DIR}/docker" "${APP_DIR}/backups"

# 4. 首次初始化正式環境變數檔（不覆蓋既有檔案）
if [ ! -f "${APP_DIR}/.env.prod" ]; then
  PG_PASS="$(openssl rand -hex 20)"
  ADMIN_PASS="PlusOne$(openssl rand -hex 6)!"

  cat > "${APP_DIR}/.env.prod" <<EOF
# =========================================================================
# Plus One Club 正式環境變數（由 VM 初始化腳本自動產生強隨機密鑰）
# 安全提醒：此檔案僅存於 VM 本機，切勿提交至 Git。
# =========================================================================

# PostgreSQL 正式資料庫設定
POSTGRES_DB=plusoneclub
POSTGRES_USER=plusone_prod_user
POSTGRES_PASSWORD=${PG_PASS}

# Spring Boot 正式設定
SPRING_PROFILES_ACTIVE=prod

# 團購範本管理者驗證碼（已自動生成隨機碼，可依需求自行改為好記的強密碼）
APP_ADMIN_CODE=${ADMIN_PASS}
# 範本建立權限模式：ADMIN_ONLY（僅管理者）或 OPEN（開放所有人建立）
APP_TEMPLATE_CREATION_MODE=ADMIN_ONLY

# 【<請更新>】正式環境 CORS（嚴格限制為你的正式前端網域，例：https://plusone.example.com）
CORS_ALLOWED_ORIGINS=https://<請更新_你的正式網域>

# 僅監聽本機迴路，外部流量統一由 Cloudflare Named Tunnel 導入（零公網入站暴露面）
PUBLIC_HTTP_BIND=127.0.0.1:8080

# 【<請更新>】Cloudflare Named Tunnel Token（請填入 Cloudflare Zero Trust 簽發的正式 Token）
CLOUDFLARE_TUNNEL_TOKEN=<請更新_CLOUDFLARE_TUNNEL_TOKEN>

# Docker 映像檔座標（由 GitHub Actions CD 自動覆寫或使用預設 latest）
BACKEND_IMAGE=ghcr.io/undead65/plus-one-club-backend:latest
FRONTEND_IMAGE=ghcr.io/undead65/plus-one-club-frontend:latest
EOF
  chmod 600 "${APP_DIR}/.env.prod"
fi

echo "Plus One Club VM initialization completed."
