#!/usr/bin/env bash
# =========================================================================
# 自動於 GitHub Repository 建立 production Environment 並設定 CD 部署變數
# （僅含非機敏資源識別名稱，零靜態金鑰、零密碼）
#
# ⚠️ 執行前請先執行 `infra/gcp-bootstrap.sh`，並將輸出結果填入下方【<請更新>】欄位！
# =========================================================================
set -euo pipefail

# ======================== 【<請更新>】GitHub 與 GCP 參數 ========================
REPO="${GITHUB_REPO:-undead65/plus-one-club}"                     # <請更新> GitHub Repo（owner/repo）
ENV_NAME="production"

GCP_PROJECT_ID="${GCP_PROJECT_ID:-plus-one-club-prod}"            # <請更新> 同 gcp-bootstrap.sh 的 PROJECT_ID
GCP_ZONE="${GCP_ZONE:-us-west1-b}"                                # <請更新> 同 gcp-bootstrap.sh 的 ZONE
GCP_VM_NAME="${GCP_VM_NAME:-plus-one-club-vm}"                    # <請更新> 同 gcp-bootstrap.sh 的 VM_NAME
GCP_CD_SA_EMAIL="${GCP_CD_SA_EMAIL:-github-cd-deployer@${GCP_PROJECT_ID}.iam.gserviceaccount.com}" # <請更新> CD SA Email
GCP_WIF_PROVIDER="${GCP_WIF_PROVIDER:-projects/<請更新_GCP_PROJECT_NUMBER>/locations/global/workloadIdentityPools/github-actions-pool/providers/github-oidc-provider}" # <請更新> 替換為 gcp-bootstrap.sh 輸出的完整 WIF Provider 路徑
# ===============================================================================

if [[ "${GCP_WIF_PROVIDER}" == *"<請更新"* ]]; then
  echo "❌ 請先將 GCP_WIF_PROVIDER 更新為 infra/gcp-bootstrap.sh 輸出的實際值（包含 GCP Project Number）。" >&2
  exit 1
fi

echo "==> [1/2] 建立 GitHub Environment (${ENV_NAME}) 並限制僅受保護分支部署..."
gh api -X PUT "repos/${REPO}/environments/${ENV_NAME}" \
  -H "Accept: application/vnd.github+json" \
  -F "deployment_branch_policy[protected_branches]=true" \
  -F "deployment_branch_policy[custom_branch_policies]=false" >/dev/null

echo "==> [2/2] 寫入 GCP 無金鑰部署 Variables 至 ${ENV_NAME} 環境..."
gh variable set GCP_PROJECT_ID   --repo "${REPO}" --env "${ENV_NAME}" --body "${GCP_PROJECT_ID}"
gh variable set GCP_ZONE         --repo "${REPO}" --env "${ENV_NAME}" --body "${GCP_ZONE}"
gh variable set GCP_VM_NAME      --repo "${REPO}" --env "${ENV_NAME}" --body "${GCP_VM_NAME}"
gh variable set GCP_CD_SA_EMAIL  --repo "${REPO}" --env "${ENV_NAME}" --body "${GCP_CD_SA_EMAIL}"
gh variable set GCP_WIF_PROVIDER --repo "${REPO}" --env "${ENV_NAME}" --body "${GCP_WIF_PROVIDER}"

echo "==> 驗證已設定的 Environment Variables："
gh variable list --repo "${REPO}" --env "${ENV_NAME}"
