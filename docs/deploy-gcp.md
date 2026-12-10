# Plus One Club — GitHub Actions & GCP 正式環境部署手冊

本專案採用與 `runrunniefam` 一致的零長期金鑰架構：**GitHub Actions (CI + DevSecOps) → GHCR → GCP Workload Identity Federation (WIF) → IAP Tunnel SSH → GCE `e2-micro` + Docker Compose + Cloudflare Named Tunnel**。

---

## 一、需更新的欄位值總覽（Checklist）

### 1. GCP 建置腳本（[infra/gcp-bootstrap.sh](../infra/gcp-bootstrap.sh)）

| 變數名稱 | 預設值 / 範例 | 說明與查詢方式 |
| :--- | :--- | :--- |
| `PROJECT_ID` | `plus-one-club-prod` | **必改**：你在 GCP Console 新建的獨立專案 ID（須全域唯一） |
| `BILLING_ACCOUNT` | `<請更新_BILLING_ACCOUNT_ID>` | **必改**：執行 `gcloud billing accounts list` 取得帳單帳戶 ID |
| `REGION` | `us-west1` | 可維持預設（或改為 `us-central1` / `us-east1`） |
| `ZONE` | `us-west1-b` | 可維持預設 |
| `GITHUB_REPO` | `undead65/plus-one-club` | 若有改 Repo 名稱或 Owner 請同步更新 |

> [!NOTE]
> GCP Always Free 免費額度為「每個 Billing Account 合計 1 台 `e2-micro`」。若帳單帳戶下已有 `runrunniefam-vm`，第二台獨立 `e2-micro` 將依 GCP 標準計費。

---

### 2. GitHub Repository / Environment 設定（[infra/setup-github-env.sh](../infra/setup-github-env.sh)）

GitHub `production` Environment 需設定以下 **Variables**（可透過執行 `infra/setup-github-env.sh` 自動寫入）：

| 類型 | 名稱 | 目標範圍 | 填入值來源 |
| :--- | :--- | :--- | :--- |
| Variable | `GCP_PROJECT_ID` | Environment: `production` | 同 `gcp-bootstrap.sh` 的 `PROJECT_ID` |
| Variable | `GCP_ZONE` | Environment: `production` | 同 `gcp-bootstrap.sh` 的 `ZONE`（例：`us-west1-b`） |
| Variable | `GCP_VM_NAME` | Environment: `production` | 預設 `plus-one-club-vm` |
| Variable | `GCP_CD_SA_EMAIL` | Environment: `production` | `github-cd-deployer@<PROJECT_ID>.iam.gserviceaccount.com` |
| Variable | `GCP_WIF_PROVIDER` | Environment: `production` | **必改**：取自 `gcp-bootstrap.sh` 最後印出的 `projects/<PROJECT_NUMBER>/locations/global/workloadIdentityPools/github-actions-pool/providers/github-oidc-provider` |
| Secret | `DISCORD_WEBHOOK` | Repository 或 `production` | **選填**：若需部署成功／失敗通知至 Discord，填入 Webhook URL；未設定會自動略過 |

> [!IMPORTANT]
> `setup-github-env.sh` 會將 `production` Environment 設為**僅允許受保護分支（Protected Branches）部署**。請至 GitHub Repo → **Settings → Branches**，為 `main` 分支建立 Branch Protection Rule（勾選 Require status checks to pass → 搜尋並勾選 `CI Quality & Security Gate`）。

---

### 3. VM 本機正式環境變數（`/opt/plus-one-club/.env.prod`）

VM 開機時由 [infra/vm-startup.sh](../infra/vm-startup.sh) 自動建立並產生強隨機資料庫與管理員密碼，部署前需透過 IAP SSH 連線進 VM 修改以下欄位：

| 欄位名稱 | 自動產生預設值 | 是否須手動更新 | 說明 |
| :--- | :--- | :--- | :--- |
| `CORS_ALLOWED_ORIGINS` | `https://<請更新_你的正式網域>` | **必改** | 填入你的正式前端網域（例：`https://plusone.example.com`，不可加尾端斜線） |
| `CLOUDFLARE_TUNNEL_TOKEN` | `<請更新_CLOUDFLARE_TUNNEL_TOKEN>` | **必改** | 填入 Cloudflare Zero Trust Tunnel Token；並在 Cloudflare Tunnel Public Hostname 指向 `http://frontend:8080`（或本機 `http://127.0.0.1:8080`） |
| `APP_ADMIN_CODE` | 隨機產生（`PlusOne...`） | 選改 | 團購範本管理者驗證碼，可查看或改為自己好記的強密碼 |
| `APP_TEMPLATE_CREATION_MODE` | `ADMIN_ONLY` | 選改 | `ADMIN_ONLY`（僅管理者建範本）或 `OPEN`（開放所有人建範本） |
| `BACKEND_IMAGE` / `FRONTEND_IMAGE` | `ghcr.io/undead65/plus-one-club-*:latest` | 若更換 GitHub Owner 須改 | 若 Repo Owner 非 `undead65`，請一併更新 [docker/docker-compose.prod.yml](../docker/docker-compose.prod.yml) 與此處座標 |

---

## 二、首次上線操作順序

1. **在 GCP Console 建立新專案**（例如 `plus-one-club-prod`）。
2. **更新並執行 GCP 初始化腳本**：
   ```bash
   # 先確認你的 Billing Account ID
   gcloud billing accounts list

   # 編輯 infra/gcp-bootstrap.sh 更新 BILLING_ACCOUNT（及必要時的 PROJECT_ID）後執行
   ./infra/gcp-bootstrap.sh
   ```
3. **更新並執行 GitHub Environment 設定腳本**：
   ```bash
   # 編輯 infra/setup-github-env.sh 填入上一步印出的 GCP_WIF_PROVIDER（含 Project Number）後執行
   ./infra/setup-github-env.sh
   ```
4. **設定 GitHub Branch Protection 與 GHCR 權限**：
   - Repo **Settings → Branches**：保護 `main` 分支（勾選 `CI Quality & Security Gate`）。
   - Repo **Settings → Actions → General → Workflow permissions**：確認至少具備讀取權限（`deploy.yml` 已於 Job 內宣告 `packages: write`）。
5. **設定 VM `.env.prod` 與 Cloudflare Tunnel**：
   ```bash
   gcloud compute ssh plus-one-club-vm --project=plus-one-club-prod --zone=us-west1-b --tunnel-through-iap
   # 進到 VM 後更新正式網域與 Cloudflare Tunnel Token
   sudo nano /opt/plus-one-club/.env.prod
   ```
   Cloudflare Zero Trust Dashboard → Networks → Tunnels → Public Hostname 設定：
   - Hostname：你的網域（例：`plusone.example.com`）
   - Service Type：`HTTP`，URL：`127.0.0.1:8080`（或 Docker 同網路 `frontend:8080`）
6. **推送程式碼上 GitHub 觸發自動 CI + CD 部署**：
   ```bash
   git push origin main
   ```
   待 `CI & Security Pipeline` 全綠後，會自動觸發 `Deploy to GCP Production` 建置映像檔並滾動更新至 VM！
