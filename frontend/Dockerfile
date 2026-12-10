# Stage 1: Build Vue 3 + Vite application
FROM node:22-alpine AS builder

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .

# 正式環境預設透過同源 Nginx 反代 /api/；本機 docker-compose 可於 build args 覆寫
ARG VITE_API_BASE_URL=/
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}

RUN npm run build

# Stage 2: 官方非 root 精簡版 Nginx（最小化攻擊面）
FROM nginx/nginx-unprivileged:stable-alpine-slim AS runtime

# 升級 Alpine 套件以套用已發布的 OS 層級安全修補（透過 APK_CACHE_BUST 避免 GHA 快取鎖死舊版套件）
USER root
ARG APK_CACHE_BUST=1
RUN apk upgrade --no-cache && : "${APK_CACHE_BUST}"

COPY --chown=101:101 nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder --chown=101:101 /app/dist /usr/share/nginx/html

USER 101
EXPOSE 8080

CMD ["nginx", "-g", "daemon off;"]
