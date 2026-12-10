#!/usr/bin/env bash
# =========================================================================
# Plus One Club — GCP 獨立部署環境一鍵建置腳本（冪等可重跑）
#
# ⚠️ 執行前請先更新下方標示【<請更新>】的參數，或透過環境變數傳入！
# 建置內容：
#   1. 連結帳單帳戶並啟用必要 GCP APIs（compute / iam / iamcredentials / sts / iap）
#   2. 建立兩組最小權限 Service Account（VM 執行帳號 + GitHub CD 部署帳號）
#   3. 建立 GitHub OIDC Workload Identity Federation（零長期 JSON 金鑰）
#   4. 建立最小暴露面防火牆規則（僅允許 IAP SSH，對外流量全面經 Cloudflare Tunnel）
#   5. 建立 us-west1-b e2-micro + 30GB pd-standard Debian 12 VM
# =========================================================================
set -euo pipefail

# ======================== 【<請更新>】核心部署參數 ========================
PROJECT_ID="${PROJECT_ID:-plus-one-club-prod}"                 # <請更新> 你的新 GCP 專案 ID（須全域唯一，請先於 GCP Console 建立專案）
BILLING_ACCOUNT="${BILLING_ACCOUNT:-<請更新_BILLING_ACCOUNT_ID>}" # <請更新> 你的 GCP 帳單帳戶 ID（可執行 `gcloud billing accounts list` 查詢）
REGION="${REGION:-us-west1}"                                   # <請更新> 區域（建議 us-west1 / us-central1 / us-east1）
ZONE="${ZONE:-us-west1-b}"                                     # <請更新> 可用區（建議 us-west1-b）
GITHUB_REPO="${GITHUB_REPO:-undead65/plus-one-club}"           # <請更新> 你的 GitHub Repository（格式：owner/repo）

# 以下資源名稱可依需求調整，或直接使用預設值
APP_SA_NAME="${APP_SA_NAME:-plus-one-club-app-sa}"
CD_SA_NAME="${CD_SA_NAME:-github-cd-deployer}"
WIF_POOL_ID="${WIF_POOL_ID:-github-actions-pool}"
WIF_PROVIDER_ID="${WIF_PROVIDER_ID:-github-oidc-provider}"
VM_NAME="${VM_NAME:-plus-one-club-vm}"
VM_TAG="${VM_TAG:-plus-one-club-web}"
# =========================================================================

if [[ "${BILLING_ACCOUNT}" == *"<請更新"* ]] || [[ "${PROJECT_ID}" == *"<請更新"* ]]; then
  echo "❌ 請先編輯 infra/gcp-bootstrap.sh 或透過環境變數設定 PROJECT_ID 與 BILLING_ACCOUNT。" >&2
  exit 1
fi

APP_SA_EMAIL="${APP_SA_NAME}@${PROJECT_ID}.iam.gserviceaccount.com"
CD_SA_EMAIL="${CD_SA_NAME}@${PROJECT_ID}.iam.gserviceaccount.com"

echo "==> [1/6] 設定作用中專案並連結帳單帳戶..."
gcloud config set project "${PROJECT_ID}" >/dev/null
gcloud billing projects link "${PROJECT_ID}" --billing-account="${BILLING_ACCOUNT}" >/dev/null

PROJECT_NUMBER="$(gcloud projects describe "${PROJECT_ID}" --format='value(projectNumber)')"
echo "    PROJECT_ID=${PROJECT_ID}, PROJECT_NUMBER=${PROJECT_NUMBER}"

echo "==> [2/6] 啟用必要 GCP APIs（首次啟用約需 1–2 分鐘）..."
gcloud services enable \
  compute.googleapis.com \
  iam.googleapis.com \
  iamcredentials.googleapis.com \
  sts.googleapis.com \
  iap.googleapis.com \
  cloudresourcemanager.googleapis.com \
  --project="${PROJECT_ID}"

echo "==> [3/6] 建立兩組最小權限 Service Accounts 與 IAM 綁定..."
if ! gcloud iam service-accounts describe "${APP_SA_EMAIL}" --project="${PROJECT_ID}" >/dev/null 2>&1; then
  gcloud iam service-accounts create "${APP_SA_NAME}" \
    --project="${PROJECT_ID}" \
    --display-name="Plus One Club App Runtime SA"
fi

if ! gcloud iam service-accounts describe "${CD_SA_EMAIL}" --project="${PROJECT_ID}" >/dev/null 2>&1; then
  gcloud iam service-accounts create "${CD_SA_NAME}" \
    --project="${PROJECT_ID}" \
    --display-name="GitHub Actions CD Deployer SA"
fi

# 等待 IAM 帳號傳播就緒
sleep 5

# GitHub CD SA：僅授權管理 VM、透過 IAP Tunnel SSH、及以 App SA 身分操作 VM
gcloud projects add-iam-policy-binding "${PROJECT_ID}" \
  --member="serviceAccount:${CD_SA_EMAIL}" \
  --role="roles/compute.instanceAdmin.v1" \
  --condition=None >/dev/null

gcloud projects add-iam-policy-binding "${PROJECT_ID}" \
  --member="serviceAccount:${CD_SA_EMAIL}" \
  --role="roles/iap.tunnelResourceAccessor" \
  --condition=None >/dev/null

gcloud iam service-accounts add-iam-policy-binding "${APP_SA_EMAIL}" \
  --project="${PROJECT_ID}" \
  --member="serviceAccount:${CD_SA_EMAIL}" \
  --role="roles/iam.serviceAccountUser" >/dev/null

echo "==> [4/6] 建立 GitHub OIDC Workload Identity Federation (WIF)..."
if ! gcloud iam workload-identity-pools describe "${WIF_POOL_ID}" \
  --project="${PROJECT_ID}" --location="global" >/dev/null 2>&1; then
  gcloud iam workload-identity-pools create "${WIF_POOL_ID}" \
    --project="${PROJECT_ID}" \
    --location="global" \
    --display-name="GitHub Actions Pool"
fi

if ! gcloud iam workload-identity-pools providers describe "${WIF_PROVIDER_ID}" \
  --project="${PROJECT_ID}" --location="global" \
  --workload-identity-pool="${WIF_POOL_ID}" >/dev/null 2>&1; then
  gcloud iam workload-identity-pools providers create-oidc "${WIF_PROVIDER_ID}" \
    --project="${PROJECT_ID}" \
    --location="global" \
    --workload-identity-pool="${WIF_POOL_ID}" \
    --display-name="GitHub OIDC Provider" \
    --issuer-uri="https://token.actions.githubusercontent.com" \
    --attribute-mapping="google.subject=assertion.sub,attribute.actor=assertion.actor,attribute.repository=assertion.repository,attribute.ref=assertion.ref" \
    --attribute-condition="assertion.repository == '${GITHUB_REPO}'"
fi

WIF_PROVIDER_RESOURCE="projects/${PROJECT_NUMBER}/locations/global/workloadIdentityPools/${WIF_POOL_ID}/providers/${WIF_PROVIDER_ID}"

gcloud iam service-accounts add-iam-policy-binding "${CD_SA_EMAIL}" \
  --project="${PROJECT_ID}" \
  --role="roles/iam.workloadIdentityUser" \
  --member="principalSet://iam.googleapis.com/projects/${PROJECT_NUMBER}/locations/global/workloadIdentityPools/${WIF_POOL_ID}/attribute.repository/${GITHUB_REPO}" >/dev/null

echo "==> [5/6] 建立最小暴露面防火牆規則（僅允許 IAP SSH，零公網入站暴露面）..."
if ! gcloud compute firewall-rules describe "allow-iap-ssh-plus-one-club" --project="${PROJECT_ID}" >/dev/null 2>&1; then
  gcloud compute firewall-rules create "allow-iap-ssh-plus-one-club" \
    --project="${PROJECT_ID}" \
    --direction=INGRESS \
    --action=ALLOW \
    --rules=tcp:22 \
    --source-ranges="35.235.240.0/20" \
    --target-tags="${VM_TAG}" \
    --description="Allow SSH strictly via GCP Identity-Aware Proxy (IAP)"
fi

# 全面採用 Cloudflare Named Tunnel 對外提供 HTTPS，主動移除預設公網 SSH 規則
if gcloud compute firewall-rules describe "default-allow-ssh" --project="${PROJECT_ID}" >/dev/null 2>&1; then
  gcloud compute firewall-rules delete "default-allow-ssh" --project="${PROJECT_ID}" --quiet || true
fi

echo "==> [6/6] 建立 GCE e2-micro VM (${VM_NAME} @ ${ZONE})..."
if ! gcloud compute instances describe "${VM_NAME}" --zone="${ZONE}" --project="${PROJECT_ID}" >/dev/null 2>&1; then
  gcloud compute instances create "${VM_NAME}" \
    --project="${PROJECT_ID}" \
    --zone="${ZONE}" \
    --machine-type="e2-micro" \
    --image-family="debian-12" \
    --image-project="debian-cloud" \
    --boot-disk-size="30GB" \
    --boot-disk-type="pd-standard" \
    --network-tier="STANDARD" \
    --tags="${VM_TAG}" \
    --service-account="${APP_SA_EMAIL}" \
    --scopes="https://www.googleapis.com/auth/cloud-platform" \
    --metadata-from-file="startup-script=infra/vm-startup.sh"
else
  echo "    VM ${VM_NAME} 已存在，跳過建立。"
fi

VM_EXTERNAL_IP="$(gcloud compute instances describe "${VM_NAME}" --zone="${ZONE}" --project="${PROJECT_ID}" --format='get(networkInterfaces[0].accessConfigs[0].natIP)')"

echo ""
echo "========================================================================="
echo "GCP 部署環境建置完成！請將以下輸出值填入 infra/setup-github-env.sh："
echo "  GCP_PROJECT_ID   : ${PROJECT_ID}"
echo "  GCP_PROJECT_NUM  : ${PROJECT_NUMBER}"
echo "  GCP_REGION       : ${REGION}"
echo "  GCP_ZONE         : ${ZONE}"
echo "  GCP_VM_NAME      : ${VM_NAME}"
echo "  GCP_VM_IP        : ${VM_EXTERNAL_IP}"
echo "  GCP_APP_SA       : ${APP_SA_EMAIL}"
echo "  GCP_CD_SA_EMAIL  : ${CD_SA_EMAIL}"
echo "  GCP_WIF_PROVIDER : ${WIF_PROVIDER_RESOURCE}"
echo "========================================================================="
