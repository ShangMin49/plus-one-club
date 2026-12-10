#!/usr/bin/env bash
# =========================================================================
# Plus One Club PostgreSQL 每日自動壓縮備份腳本（支援本機 30 天輪替）
# 建議搭配 crontab：
#   30 3 * * * /opt/plus-one-club/docker/backup-postgres.sh >> /var/log/plus-one-club-backup.log 2>&1
# =========================================================================
set -euo pipefail

CONTAINER_NAME="${POSTGRES_CONTAINER:-plus-one-club-prod-postgres}"
DB_USER="${POSTGRES_USER:-plusone}"
DB_NAME="${POSTGRES_DB:-plusoneclub}"
BACKUP_DIR="${BACKUP_DIR:-/opt/plus-one-club/backups}"
RETENTION_DAYS="${BACKUP_RETENTION_DAYS:-30}"

TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
FILENAME="plusoneclub_${TIMESTAMP}.sql.gz"
TARGET_PATH="${BACKUP_DIR}/${FILENAME}"

mkdir -p "${BACKUP_DIR}"

echo "[$(date -Iseconds)] 開始備份資料庫 ${DB_NAME}（容器：${CONTAINER_NAME}）..."
docker exec "${CONTAINER_NAME}" pg_dump -U "${DB_USER}" -d "${DB_NAME}" --clean --if-exists | gzip -9 > "${TARGET_PATH}"
echo "[$(date -Iseconds)] 本機備份完成：${TARGET_PATH} ($(du -h "${TARGET_PATH}" | awk '{print $1}'))"

# 清理超過保留天數的本機舊備份
find "${BACKUP_DIR}" -name "plusoneclub_*.sql.gz" -type f -mtime +"${RETENTION_DAYS}" -delete
echo "[$(date -Iseconds)] 備份與舊檔輪替（保留 ${RETENTION_DAYS} 天）全部完成。"
