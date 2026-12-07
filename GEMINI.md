# Plus One Club — Swarm 協作與開發憲法（GEMINI.md）

> **所有 Agent（Coordinator / Backend / Frontend / QA）在執行任何開發或審查任務前，必須先完整閱讀本文件與共同合約。**

---

## 1. 共同合約與唯讀原則（Contract-First）

本專案的 **Single Source of Truth（單一事實來源）** 為以下兩份合約文件：

1. `docs/spec.md`：產品需求、資料庫 Schema、商業邏輯與邊界條件。
2. `docs/openapi.yaml`：前後端 API 路徑、Request/Response Schema、HTTP 狀態碼與錯誤碼。

### 鐵律

- **嚴禁 Worker 私自修改合約**：`docs/spec.md`、`docs/openapi.yaml` 與 `GEMINI.md` 僅允許 **Coordinator** 修改。
- **發現規格衝突時的處理流程**：若實作過程中發現規格缺漏或矛盾，**禁止自行腦補或私下更改欄位名稱**，必須立即在 Swarm 討論板向 Coordinator 回報並提出建議方案，待合約更新後再實作。
- **前後端解耦並行**：Frontend Agent 不必等待 Backend 完成，應直接依據 `docs/openapi.yaml` 定義 TypeScript 型別與 API Client（必要時可搭配 Mock 開發與測試）。

---

## 2. Swarm 角色分工與目錄所有權（Directory Ownership）

為防止並行修改造成 Merge Conflict，各角色嚴格遵守以下寫入權限：

| 角色 | 允許寫入的目錄 / 檔案 | 職責摘要 |
| :--- | :--- | :--- |
| **Coordinator** | `GEMINI.md`, `docs/*`, 根目錄整合 | 拆解任務、維護合約、整合各 Worker 分支並執行最終驗收 |
| **Backend Worker** | `backend/**`, `docker/docker-compose.yml` | 實作 Spring Boot API、JPA Entity、商業邏輯、PostgreSQL 與容器化設定與單元測試 |
| **Frontend Worker** | `frontend/**` | 實作 Vue 3 + Vite + TypeScript + Tailwind CSS 畫面、API 串接與前端測試 |
| **QA / Verifier** | *唯讀（不可修改業務程式碼）* | 比對實作與 `docs/openapi.yaml` 一致性、執行前後端測試與涵蓋率驗證、回報 Bug 給對應 Worker |

---

## 3. 本機開發環境說明（避坑指南）

- **Java / Maven**：
  - 本機已安裝 `Apache Maven 3.10.2`（內建使用 Homebrew OpenJDK：`/opt/homebrew/Cellar/openjdk/27.0.1.1/libexec/openjdk.jdk/Contents/Home`）。
  - 系統預設 `PATH` 未包含 `java` 指令；請一律透過 `mvn test`、`mvn verify`、`mvn spring-boot:run` 執行，或於需要時明確指定 `JAVA_HOME`。
  - `pom.xml` 請設定目標相容版本為 Java 21（`<maven.compiler.release>21</maven.compiler.release>`）。
- **Node.js**：本機已安裝 Node.js `v26.x`，前端請使用 `npm` 管理相依套件。
- **PostgreSQL**：透過根目錄 `docker-compose.yml` 啟動 PostgreSQL 16（Port `5432`）；單元測試不可依賴外部執行中的資料庫。
- **檔案搜尋邊界**：搜尋與分析程式碼時，嚴格忽略 `target/`、`node_modules/`、`.git/`、`dist/` 與 `logs/`。

---

## 4. 工程品質與測試門檻（Merge Gate）

### 4.1 語言與命名規範

- **對話、文件與程式碼註解**：一律使用**繁體中文（台灣慣用語）**；常見技術專有名詞（API、DTO、Entity、Component 等）保留英文。
- **程式碼命名**：類別、變數、函式與檔名維持標準英文慣例（Java：`PascalCase` / `camelCase`；Vue 元件：`PascalCase.vue`；API JSON：`camelCase`）。

### 4.2 Git 分支與合併原則

- 嚴禁直接在 `main` 分支開發；每個 Worker 必須在獨立分支或 Swarm 獨立工作區（`workspace: "share"` 或 `"branch"`）作業。
- 合併回 `main` 前，必須全部通過：單元測試全綠 + 涵蓋率達標 + 程式碼清理完成。

### 4.3 Backend（Spring Boot）強制規範

- **一對一獨立測試檔案**：嚴禁將多個類別的測試寫在同一支測試檔。必須遵守 `XxxController` → `XxxControllerTest`、`XxxService` → `XxxServiceTest` 的對應結構。
- **Controller 層測試**：一律使用 `MockMvc`（搭配 `@WebMvcTest`），完整驗證 URL 路由、Request Validation（`400`）、Header 驗證（`403`）、業務錯誤（`404` / `409`）與回傳 JSON 欄位（特別驗證不外洩 `hostCode` 與 `cancelCode`）。
- **Service 層測試**：一律使用 `Mockito` 隔離 Repository，覆蓋所有正常流程與邊界條件（額滿、逾期、已關閉活動取消權限等）。
- **涵蓋率門檻**：配置 JaCoCo，行涵蓋率（Line Coverage）與分支涵蓋率（Branch Coverage）皆須達 **≥ 75%**。
- **錯誤處理**：實作全域 `@RestControllerAdvice`，所有錯誤統一回傳符合 `docs/openapi.yaml` 的 `ErrorResponse` 格式。

### 4.4 Frontend（Vue 3 + TypeScript + Tailwind CSS）強制規範

- **嚴格型別**：`frontend/src/types/` 下的型別必須與 `docs/openapi.yaml` 100% 對應，嚴禁使用 `any`。
- **樣式與 UI 規範**：統一使用 Tailwind CSS，元件結構保持乾淨、語意化，方便後續對接 Stitch 設計稿或視覺調整。
- **驗證門檻**：交付前必須通過 `npm run build`（含 `vue-tsc` 型別檢查）與 Vitest 核心單元測試。

### 4.5 交付前程式碼清理（Post-Development Cleanup）

交付任務前必須完成：

1. **Optimize Imports**：移除未使用 Import，禁止萬用字元 `*` 匯入。
2. **Reformat Code**：統一縮排與程式碼格式。
3. **Code Cleanup**：移除未使用的變數、Dead Code 與除錯用 `console.log` / `System.out.println`。

---

## 5. Swarm 回報標準（Definition of Done Report）

Worker 完成任務於討論板回報時，必須包含以下資訊：

1. **異動摘要**：建立或修改的檔案清單。
2. **驗證證據**：實際執行的指令與通過結果（例如 `mvn verify` 測試數與 JaCoCo 涵蓋率、`npm run build` 與 `npm test` 結果）。
3. **合約合規確認**：明確宣告已逐項核對 `docs/openapi.yaml` 與 `docs/spec.md`，無未經核准的規格偏離。
