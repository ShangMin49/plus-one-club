# Plus One Club (+1 揪團俱樂部) — 產品與系統規格書

> 本文件為 `plus-one-club` 專案的 **Single Source of Truth（單一事實來源）**。
> 所有參與開發的 Agent（Backend / Frontend / QA）皆須嚴格遵循本規格與 [openapi.yaml](./openapi.yaml) 進行實作與驗證。

---

## 1. 專案概述與核心場景

`plus-one-club` 是一個免登入、開箱即用的通用型「**+1 揪團與跟團登記**」工具，解決日常群組中接龍混亂、難以統計份數與對帳的痛點。

### 適用場景

- **公司 / 社團聚餐揪團**：統計出席人數與飲食備註。
- **羽球 / 運動臨打 +1**：有明確名額上限（額滿即止），方便臨時找咖。
- **團購登記**：記錄每位跟團者的購買數量與品項備註。
- **訂下午茶 / 手搖飲**：無人數上限，重點在於品項備註（如「珍奶微糖微冰」）與團主逐筆核對收款／餐點。

---

## 2. 技術棧與架構規範

### 2.1 Backend

- **框架**：Spring Boot 3.4.x（Web、Validation、Data JPA）
- **語言與建置工具**：Java 21（相容本機 Maven 3.10+）
- **資料庫**：
  - 本機預設開發（Default Profile）：H2 檔案模式（`jdbc:h2:file:./data/plusoneclub;MODE=PostgreSQL`，啟用 `/h2-console`），免開 Docker 即可開發。
  - 正式部署與容器整合（`prod` Profile）：PostgreSQL 16（透過 `docker/docker-compose.yml` 啟動，本機對外 Port 預設 `${POSTGRES_PORT:-5433}:5432` 避免與其他專案衝突）。
- **測試框架**：JUnit 5 + Mockito（Service 層）+ `MockMvc` / `@WebMvcTest`（Controller 層）+ JaCoCo（涵蓋率門檻 ≥ 75%）
- **預設埠號**：`http://localhost:8080`
- **CORS**：開發環境允許 `http://localhost:5173` 存取 `/api/**`

### 2.2 Frontend

- **框架**：Vue 3（`<script setup lang="ts">` Composition API）
- **建置工具**：Vite + TypeScript
- **樣式系統**：Tailwind CSS（便於後續與 Google Stitch 設計稿或 UI 元件無縫銜接）
- **路由與狀態**：Vue Router + Pinia（或輕量 Composable）
- **API 層**：集中於 `frontend/src/api/`，嚴格對應 [openapi.yaml](./openapi.yaml) 的型別定義
- **測試框架**：Vitest + Vue Test Utils（核心元件與邏輯單元測試）
- **預設埠號**：`http://localhost:5173`

---

## 3. 目錄結構與 Swarm 檔案所有權（Ownership）

為避免多 Agent 在 Swarm 模式中發生檔案衝突，各角色嚴格遵守以下目錄邊界：

```text
plus-one-club/
├── GEMINI.md                # 全域協作憲法（僅 Coordinator 可修改）
├── docker-compose.yml       # PostgreSQL 16 本地環境設定（Backend 維護）
├── docs/
│   ├── spec.md              # 產品與架構規格書（合約，唯讀）
│   └── openapi.yaml         # API 合約（合約，唯讀）
├── backend/                 # [Backend Agent 所有] Spring Boot 專案
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/plusoneclub/...
│       ├── main/resources/application.yml
│       └── test/java/com/plusoneclub/...
└── frontend/                # [Frontend Agent 所有] Vue 3 + Vite 專案
    ├── package.json
    └── src/
        ├── api/
        ├── components/
        ├── views/
        └── types/
```

> **QA / Verifier Agent**：擁有整個專案的**讀取與測試執行權限**，負責比對實作與 `openapi.yaml` 合約一致性、執行前後端測試與涵蓋率檢查，以及驗證端對端流程；發現問題時在討論區回報對應 Worker 修正，不直接跨區改寫業務程式碼。

---

## 4. 資料模型與資料庫 Schema（PostgreSQL）

### 4.1 `activities`（活動 / 開團主表）

| 欄位名稱 | 型別 | 限制 | 說明 |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK, NOT NULL | 活動唯一識別碼 |
| `title` | `VARCHAR(100)` | NOT NULL | 活動標題（例：「週五下午茶：五十嵐」） |
| `category` | `VARCHAR(20)` | NOT NULL | 分類：`DINING` / `BADMINTON` / `GROUP_BUY` / `DRINKS` / `OTHER` |
| `description` | `TEXT` | NULL | 活動說明（地點、費用、匯款資訊等） |
| `host_name` | `VARCHAR(50)` | NOT NULL | 團主暱稱 |
| `host_code` | `VARCHAR(32)` | NOT NULL | 系統產生的團主管理碼（6 碼大寫英數），**僅建立時回傳一次，列表與詳情 API 不可外洩** |
| `max_capacity` | `INTEGER` | NULL | 名額 / 份數上限；`NULL` 代表無上限；若有值必須 `>= 1` |
| `deadline` | `TIMESTAMPTZ` | NULL | 報名截止時間（選填，ISO-8601 UTC） |
| `status` | `VARCHAR(20)` | NOT NULL, DEFAULT `'OPEN'` | 活動狀態：`OPEN` / `CLOSED` |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | 建立時間 |
| `updated_at` | `TIMESTAMPTZ` | NOT NULL | 最後更新時間 |

### 4.2 `registrations`（跟團 / +1 報名表）

| 欄位名稱 | 型別 | 限制 | 說明 |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK, NOT NULL | 報名紀錄唯一識別碼 |
| `activity_id` | `UUID` | FK → `activities.id`, NOT NULL | 所屬活動 ID |
| `participant_name` | `VARCHAR(50)` | NOT NULL | 參加者暱稱（允許同名，以支援幫同事代訂） |
| `quantity` | `INTEGER` | NOT NULL, DEFAULT `1` | 報名人數 / 份數（必須 `>= 1`） |
| `note` | `VARCHAR(255)` | NULL | 備註 / 點餐內容（例：「四季春微糖去冰」） |
| `confirmed` | `BOOLEAN` | NOT NULL, DEFAULT `FALSE` | 團主是否已確認該筆名單（如：已收款、已核對餐點） |
| `cancel_code` | `VARCHAR(32)` | NOT NULL | 系統產生的取消碼（6 碼大寫英數），**僅報名成功時回傳一次，列表與詳情 API 不可外洩** |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | 報名時間 |

### 4.3 `activity_images`（活動菜單 / 附圖表）

| 欄位名稱 | 型別 | 限制 | 說明 |
| :--- | :--- | :--- | :--- |
| `id` | `UUID` | PK, NOT NULL | 圖片唯一識別碼 |
| `activity_id` | `UUID` | FK → `activities.id`, NOT NULL | 所屬活動 ID |
| `original_filename` | `VARCHAR(255)` | NOT NULL | 原始檔名（僅供顯示） |
| `content_type` | `VARCHAR(100)` | NOT NULL | 圖片 MIME Type（`image/jpeg` / `image/png` / `image/webp` / `image/gif`） |
| `file_size` | `BIGINT` | NOT NULL | 檔案大小（bytes，上限 5 MB） |
| `storage_filename` | `VARCHAR(255)` | NOT NULL | 系統產生的安全檔名（`<uuid>.<ext>`），存於磁碟 `app.upload-dir`，**API 嚴禁外洩** |
| `display_order` | `INTEGER` | NOT NULL | 顯示排序（由 0 起算升冪） |
| `created_at` | `TIMESTAMPTZ` | NOT NULL | 上傳時間 |

---

## 5. 核心商業邏輯與邊界條件（Business Rules & Edge Cases）

### 5.1 開團（Create Activity）

- 必填：`title`（1~100 字）、`category`、`hostName`（1~50 字）。
- 選填：`description`、`maxCapacity`（若填寫須 `>= 1`）、`deadline`。
- 建立成功後，後端自動產生 6 碼大寫英數 `hostCode` 並隨 Response 回傳（前端應提示團主保存，並自動存入 `localStorage` 對應 `activityId`）。

### 5.2 瀏覽活動列表與詳情（List & Detail）

- **列表頁**：支援依 `status`（`OPEN` / `CLOSED`）與 `category` 篩選，依 `createdAt` 降冪排序，並回傳即時計算的 `currentCount`（所有報名紀錄的 `quantity` 加總）。
- **詳情頁**：回傳活動完整資訊、`currentCount`、`confirmedCount`（`confirmed = true` 的 `quantity` 加總）以及完整 `registrations` 列表（依 `createdAt` 升冪排序）。
- **資安邊界**：列表與詳情回傳的 JSON **嚴禁包含 `hostCode` 與 `cancelCode`**。

### 5.3 報名 +1（Create Registration）

- 檢查活動是否存在：不存在回傳 **`404 Not Found`**。
- 檢查活動狀態：若活動為 `CLOSED`，或已超過 `deadline`（`now > deadline`），拒絕報名並回傳 **`409 Conflict`**（錯誤碼 `ACTIVITY_CLOSED`）。
- 檢查名額上限：若 `maxCapacity != null` 且 `currentCount + quantity > maxCapacity`，拒絕報名並回傳 **`409 Conflict`**（錯誤碼 `CAPACITY_EXCEEDED`）。
- 檢查數量：`quantity < 1` 回傳 **`400 Bad Request`**。
- 報名成功後，後端產生 6 碼大寫英數 `cancelCode` 並隨 Response 回傳（前端可存入 `localStorage` 方便使用者自行取消）。

### 5.4 取消 +1（Cancel Registration）

- 需在 Request Header 帶入 `X-Cancel-Code` **或** `X-Host-Code`（允許參加者自行取消，或由團主移除異常報名）。
- 驗證失敗（未帶 Header 或驗證碼錯誤）回傳 **`403 Forbidden`**（錯誤碼 `INVALID_AUTH_CODE`）。
- 若活動狀態已為 `CLOSED`，僅允許團主（`X-Host-Code`）移除，一般參加者不可自行取消（回傳 **`409 Conflict`**，錯誤碼 `ACTIVITY_CLOSED`）。
- 成功刪除回傳 **`204 No Content`**。

### 5.5 團主確認跟團名單（Confirm / Unconfirm Registration）

- 需在 Request Header 帶入 `X-Host-Code`；驗證失敗回傳 **`403 Forbidden`**。
- 團主可針對單筆報名紀錄切換 `confirmed: true | false`（即使活動已 `CLOSED`，團主仍可核對收款與確認名單）。

### 5.6 團主關閉活動（Close Activity）

- 需在 Request Header 帶入 `X-Host-Code`；驗證失敗回傳 **`403 Forbidden`**。
- 將活動狀態更新為 `CLOSED`（若原本已是 `CLOSED`，保持冪等性回傳 `200 OK`）。

### 5.7 活動多張圖片上傳、檢視與刪除（Menu Images）

- **適用分類**：所有活動分類皆可上傳圖片（如菜單、價目表、場地照），前端於 `DRINKS` / `GROUP_BUY` 分類特別提示可上傳菜單。
- **儲存機制**：檔案儲存於伺服器磁碟（`app.upload-dir`，預設 `./uploads`；Docker `prod` 掛載 `uploads_data:/app/uploads`），資料庫 `activity_images` 僅存 Metadata，API 透過 `GET /api/activities/{activityId}/images/{imageId}` 提供圖片串流並附帶 `Cache-Control`。
- **上傳限制（`POST /api/activities/{activityId}/images`）**：
  - 需驗證 `X-Host-Code`，錯誤或缺失回 **`403 Forbidden`**（`INVALID_AUTH_CODE`）。
  - 支援一次上傳多檔（`multipart/form-data`，欄位 `files`）。
  - 允許 MIME Type：`image/jpeg`、`image/png`、`image/webp`、`image/gif`；不符或空檔回 **`400 Bad Request`**（`INVALID_IMAGE_FILE`）。
  - 單張大小上限 **5 MB**（超限回 **`413 Payload Too Large`**，錯誤碼 `FILE_TOO_LARGE`）。
  - 單一活動總張數上限 **5 張**（既有張數 + 本次張數 > 5 回 **`400 Bad Request`**，錯誤碼 `IMAGE_LIMIT_EXCEEDED`）。
- **刪除圖片（`DELETE /api/activities/{activityId}/images/{imageId}`）**：
  - 需驗證 `X-Host-Code`，同時刪除資料庫紀錄與磁碟實體檔案，成功回 **`204 No Content`**；圖片不存在或不屬於該活動回 **`404 Not Found`**（`IMAGE_NOT_FOUND`）。
- **列表與詳情整合**：`ActivitySummary` 新增 `imageCount`（張數）；`ActivityDetail` 新增 `images` 陣列（依 `displayOrder` 升冪排序，不含 `storageFilename`）。

---

## 6. 前端畫面與使用者流程（UI Scope）

1. **活動大廳（`/`）**：
   - 分類篩選標籤（全部 / 聚餐 / 羽球 / 團購 / 飲料 / 其他）與狀態切換（進行中 / 已結束）。
   - 活動卡片顯示：分類徽章、標題、團主、目前人數 / 上限進度條、截止時間、狀態標籤、以及「附 N 張菜單圖」提示（當 `imageCount > 0`）。
   - 「+ 發起新活動」按鈕（開啟表單頁或 Modal）。
2. **開團表單（`/create` 或 Modal）**：
   - 填寫標題、分類、說明、團主暱稱、上限（可留空）、截止時間（可留空），並可**選擇多張菜單圖片（最多 5 張、單張 ≤ 5MB，附即時縮圖預覽與移除）**；於飲料/團購分類特別提示可上傳菜單。
   - 送出時前端自動先建立活動取得 `id` 與 `hostCode`，若有選取圖片則緊接著以 `X-Host-Code` 上傳圖片；完成後彈出提示框顯示 **`hostCode`**（附一鍵複製按鈕），並自動儲存至 `localStorage`，再導向活動詳情頁。
3. **活動詳情與 +1 頁（`/activities/:id`）**：
   - 顯示活動資訊、進度統計（總數 / 已確認數 / 上限）。
   - **菜單圖片畫廊與放大燈箱（Lightbox）**：顯示所有附圖縮圖，點擊圖片開啟全螢幕燈箱檢視並支援左右切換（與鍵盤 `ESC` / 方向鍵操作）。
   - **+1 報名表單**（活動 `OPEN` 時啟用）：輸入暱稱、數量、備註；成功後提示並保存 `cancelCode`。
   - **跟團名單列表**：顯示暱稱、數量、備註、確認狀態徽章；若本機有該筆 `cancelCode`（或使用者手動輸入），顯示「取消 +1」按鈕。
   - **團主管理面板**：自動偵測 `localStorage` 的 `hostCode`（或提供「輸入團主管理碼」入口）；驗證後可在名單每列切換「已確認 / 未確認」、補傳或刪除活動圖片（最多 5 張）、以及點擊「關閉活動」。

---

## 7. 驗收標準（Definition of Done）

- [ ] Backend 所有 API 路徑、HTTP Status、Request/Response 欄位與錯誤格式 100% 符合 `docs/openapi.yaml`。
- [ ] Backend 單元測試（Controller 用 `MockMvc`，Service 用 `Mockito`）全數通過，JaCoCo 涵蓋率 ≥ 75%。
- [ ] Frontend 所有頁面與互動流程可正常運作，TypeScript 型別檢查與建置（`npm run build`）無錯誤，核心元件測試通過。
- [ ] 前後端透過 `docker-compose up -d` 啟動 PostgreSQL 後可完整跑通「開團 → +1 → 確認名單 → 關閉活動 → 額滿/權限錯誤處理」端對端流程。
