# SƠ ĐỒ KIẾN TRÚC VÀ THIẾT KẾ HỆ THỐNG `HospitalDrugMining` (17 SƠ ĐỒ MERMAID)

> Cập nhật theo kiến trúc v2.0 (phiên bản hóa dữ liệu, vòng đời mô hình, AJAX phân tích tại đơn thuốc, benchmark & thống kê thực nghiệm).

## 1. Use Case Diagram
```mermaid
flowchart LR
    Admin["Quản trị viên (ADMIN)"]
    Doctor["Bác sĩ (DOCTOR)"]
    UC1(["Đăng nhập & Phân quyền RBAC/CSRF"])
    UC2(["Quản lý Dataset MIMIC-III & Manifest"])
    UC3(["Phân tích EDA chuyên sâu & Tiền xử lý phiên bản hóa"])
    UC4(["Chạy khai phá Apriori / FP-Growth trên tập TRAIN"])
    UC5(["Đánh giá Validation/Test, Phê duyệt, Kích hoạt & Rollback Mô hình"])
    UC6(["Quản lý Bệnh nhân, Đợt NV, Thuốc & Lập đơn thuốc minh họa"])
    UC7(["Phân tích tổ hợp thuốc AJAX tại màn hình Đơn thuốc & Tra cứu chuyên sâu"])

    Admin --> UC1
    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC6
    Admin --> UC7
    Doctor --> UC1
    Doctor --> UC6
    Doctor --> UC7
```

## 2. Sơ đồ quy trình CRISP-DM
```mermaid
flowchart LR
    B1["1. Business Understanding - RQ1..RQ4 & Tieu chi do luong"] --> B2["2. Data Understanding - MIMIC-III Demo v1.4 & EDA"]
    B2 --> B3["3. Data Preparation - Lam sach, chuan hoa v2, Split theo SUBJECT_ID"]
    B3 --> B4["4. Modeling - Apriori & FP-Growth cung AssociationRuleGenerator"]
    B4 --> B5["5. Evaluation - Validation Selection, Test Evaluation, 5 Baselines, CI"]
    B5 --> B6["6. Deployment - Spring Boot, MariaDB, Model Lifecycle & Prescriptions AJAX"]
    B5 -. "Tinh chinh tham so tren Validation" .-> B4
    B3 -. "Kiem chung chat luong" .-> B2
```

## 3. Data Flow Diagram (DFD tổng thể)
```mermaid
flowchart TD
    RawCSV["datasets/raw/*.csv (MIMIC-III Demo v1.4)"] --> Ingest["DataPreprocessingService.importFromCsvFile"]
    Ingest --> RawTbl["MariaDB: datasets, dataset_versions, raw_prescriptions"]
    RawTbl --> Prep["DataPreprocessingService.runVersionedPreprocessing"]
    Prep --> PrepTbl["preprocessing_runs, preprocessing_configs, split_manifests, versioned_drug_mappings"]
    Prep --> TxTbl["mining_transactions & mining_transaction_items"]
    TxTbl -- "Chi split_set = TRAIN" --> Mine["MiningService (Apriori / FP-Growth)"]
    Mine --> RuleTbl["mining_runs, frequent_itemsets, association_rules"]
    TxTbl -- "VALIDATION / TEST" --> Eval["ModelEvaluationService"]
    RuleTbl --> Eval
    Eval --> EvalTbl["evaluation_results"]
    EvalTbl --> Select["ModelSelectionService & ModelVersionService"]
    Select --> ModelTbl["model_versions (ACTIVE)"]
    ModelTbl --> Rec["RecommendationService + TWOSIDES Signals"]
    Rec --> UI["Web UI (/prescriptions/new & /recommendations)"]
```

## 4. Activity Diagram - Quy trình tiền xử lý dữ liệu phiên bản hóa
```mermaid
flowchart TD
    S["Đọc raw_prescriptions theo datasetId"] --> Cfg["Tạo DatasetVersion, PreprocessingConfig & PreprocessingRun"]
    Cfg --> Filter1{"Thiếu subject_id / hadm_id / tên thuốc?"}
    Filter1 -- "Có" --> Rem1["Đánh dấu không hợp lệ + ghi removal_reason"]
    Filter1 -- "Không" --> Filter2{"drug_type = BASE & excludeBaseFluids = true?"}
    Filter2 -- "Có" --> Rem2["Loại dung môi pha truyền (IV_BASE_CARRIER_FLUID)"]
    Filter2 -- "Không" --> Filter3{"enddate < startdate?"}
    Filter3 -- "Có" --> Rem3["Loại bản ghi lỗi ngày (INVALID_DATE_RANGE)"]
    Filter3 -- "Không" --> Norm["Chuẩn hóa tên thuốc có ranh giới từ NF + Từ điển đồng nghĩa"]
    Norm --> Dedup{"Trùng khóa (hadm, start, end, drug, route)?"}
    Dedup -- "Có" --> Rem4["Loại bản ghi trùng (DUPLICATE_RECORD)"]
    Dedup -- "Không" --> Map["Lưu versioned_drug_mappings + Split 70/15/15 theo subject_id"]
    Map --> VerifySplit{"Tập TRAIN / VAL / TEST tách biệt hoàn toàn?"}
    VerifySplit -- "Không" --> Abort["Ném BusinessValidationException"]
    VerifySplit -- "Có" --> SaveTx["Tạo mining_transactions (ADMISSION / TEMPORAL) gắn preprocessing_run_id"]
```

## 5. Sơ đồ so sánh phương pháp tạo giao dịch (RQ2)
```mermaid
flowchart LR
    Cleaned["Dữ liệu đã làm sạch (cleaned_prescriptions)"] --> M1["ADMISSION - Gom theo hadm_id"]
    Cleaned --> M2["TEMPORAL - Gom theo (hadm_id, ngày chồng lấn) có temporal_max_span_days"]
    M1 --> SharedSplit["Cùng SplitManifest theo subject_id (Zero Leakage)"]
    M2 --> SharedSplit
    SharedSplit --> Compare["So sánh số giao dịch, độ dài trung vị, số luật & độ ổn định Validation/Test"]
```

## 6. Lưu đồ thuật toán Apriori
```mermaid
flowchart TD
    A0["Input: Tập giao dịch T, MinSupport, MinConfidence, MinLift, MaxSize"] --> A1["Quét T đếm item đơn -> lọc L1 >= minRequiredCount"]
    A1 --> A2["k = 2"]
    A2 --> A3{"L_{k-1} rỗng hoặc k > MaxSize?"}
    A3 -- "Có" --> A7["Tổng hợp Frequent Itemsets"]
    A3 -- "Không" --> A4["CandidateGenerator: Ghép L_{k-1} & Cắt tỉa tập con -> Ck"]
    A4 --> A5["SupportCalculator: Đếm support của Ck dùng anchor item index"]
    A5 --> A6["Lọc Ck >= minRequiredCount -> Lk; k = k + 1"]
    A6 --> A3
    A7 --> A8["AssociationRuleGenerator: Sinh luật X -> Y & tính 5 chỉ số"]
```

## 7. Lưu đồ thuật toán FP-Growth
```mermaid
flowchart TD
    F0["Input: Tập giao dịch T, MinSupport, MaxSize"] --> F1["Quét T lần 1: Lọc item >= minRequiredCount & sắp giảm dần"]
    F1 --> F2["Quét T lần 2: Chèn giao dịch vào FP-Tree + HeaderTable"]
    F2 --> F3["Duyệt ngược HeaderTable (tần suất tăng dần)"]
    F3 --> F4["Kết hợp hậu tố -> ghi Frequent Itemset"]
    F4 --> F5{"Độ dài < MaxSize?"}
    F5 -- "Có" --> F6["Trích ConditionalPatternBase & dựng Conditional FP-Tree"]
    F6 --> F7{"Conditional tree khác rỗng?"}
    F7 -- "Có" --> F3
    F7 -- "Không" --> F8["Item kế tiếp"]
    F5 -- "Không" --> F8
    F8 --> F9["AssociationRuleGenerator (dùng chung): Sinh & lọc luật kết hợp"]
```

## 8. Class Diagram - Module Khai phá Dữ liệu (DMML)
```mermaid
classDiagram
    class AssociationMiningAlgorithm {
        <<interface>>
        +getAlgorithmName() String
        +mine(transactions, config) MiningResult
    }
    class AprioriAlgorithm {
        -candidateGenerator CandidateGenerator
        -supportCalculator SupportCalculator
        -ruleGenerator AssociationRuleGenerator
        +mine(transactions, config) MiningResult
    }
    class FPGrowthAlgorithm {
        -ruleGenerator AssociationRuleGenerator
        +mine(transactions, config) MiningResult
    }
    class RuleMetricsCalculator {
        +support(count, total) double
        +confidence(countAB, countA) double
        +lift(supAB, supA, supB) double
        +conviction(supB, conf) double
    }
    class AssociationRuleGenerator {
        +generateRules(itemsets, totalTx, config) List~AssociationRule~
    }
    class MiningService {
        +createPendingRun(algo, req, user) MiningRun
        +executeMiningRun(runId) MiningRun
    }
    class ModelEvaluationService {
        +evaluateRun(runId, scope, user) List~EvaluationResult~
        +computeMedianLift(rules, scope) double
    }
    class ModelSelectionService {
        +selectBestModelOnValidation(runs, minRules) CandidateScore
    }
    AssociationMiningAlgorithm <|.. AprioriAlgorithm
    AssociationMiningAlgorithm <|.. FPGrowthAlgorithm
    AprioriAlgorithm --> AssociationRuleGenerator
    FPGrowthAlgorithm --> AssociationRuleGenerator
    AssociationRuleGenerator --> RuleMetricsCalculator
    MiningService --> AssociationMiningAlgorithm
    ModelEvaluationService --> RuleMetricsCalculator
    ModelSelectionService --> ModelEvaluationService
```

## 9. ER Diagram (Cơ sở dữ liệu MariaDB `hospital_drug_mining` - 32 bảng)
```mermaid
erDiagram
    USERS ||--o{ PRESCRIPTIONS : prescribes
    PATIENTS ||--o{ ADMISSIONS : has
    ADMISSIONS ||--o{ PRESCRIPTIONS : contains
    PRESCRIPTIONS ||--o{ PRESCRIPTION_DETAILS : details
    DRUGS ||--o{ PRESCRIPTION_DETAILS : references

    DATASETS ||--o{ DATASET_VERSIONS : versions
    DATASETS ||--o{ RAW_PRESCRIPTIONS : stores
    DATASETS ||--o{ PREPROCESSING_RUNS : runs
    PREPROCESSING_CONFIGS ||--o{ PREPROCESSING_RUNS : configures
    PREPROCESSING_RUNS ||--|| SPLIT_MANIFESTS : splits
    PREPROCESSING_RUNS ||--o{ VERSIONED_DRUG_MAPPINGS : maps
    PREPROCESSING_RUNS ||--o{ MINING_TRANSACTIONS : produces
    MINING_TRANSACTIONS ||--o{ MINING_TRANSACTION_ITEMS : contains

    PREPROCESSING_RUNS ||--o{ MINING_RUNS : feeds
    MINING_RUNS ||--o{ FREQUENT_ITEMSETS : discovers
    MINING_RUNS ||--o{ ASSOCIATION_RULES : generates
    ASSOCIATION_RULES ||--o{ ASSOCIATION_RULE_ITEMS : items
    MINING_RUNS ||--o{ EVALUATION_RESULTS : metrics
    MINING_RUNS ||--o{ MODEL_VERSIONS : packages
    MODEL_VERSIONS ||--o{ RECOMMENDATION_LOGS : logs
    PREPROCESSING_RUNS ||--o{ EXPERIMENT_RUNS : benchmarks
```

## 10. State Machine Diagram - Vòng đời Phiên bản Mô hình (`ModelVersion`)
```mermaid
stateDiagram-v2
    [*] --> DRAFT: createFromRun (splitScope = TRAIN)
    DRAFT --> VALIDATED: Có EvaluationResult VALIDATION
    VALIDATED --> TESTED: Có EvaluationResult TEST
    TESTED --> APPROVED: approveModel (Kiểm tra Gate)
    APPROVED --> ACTIVE: activateModel (Khóa và lưu trữ bản cũ)
    ACTIVE --> ARCHIVED: Bản mới kích hoạt hoặc Rollback
    ARCHIVED --> ACTIVE: rollbackToPrevious
```

## 11. Sequence Diagram - Phân tích tổ hợp thuốc AJAX tại màn hình Đơn thuốc
```mermaid
sequenceDiagram
    actor Doctor as Bác sĩ (/prescriptions/new)
    participant UI as prescription_form.html (JS Fetch)
    participant Sec as SecurityConfig (CSRF + RBAC)
    participant Ctrl as ApiMiningController
    participant Rec as RecommendationService
    participant DB as MariaDB (Model ACTIVE + Rules + TWOSIDES)

    Doctor->>UI: Chọn danh sách thuốc & nhấn Phân tích tổ hợp thuốc
    UI->>Sec: POST /api/recommendations + Header X-XSRF-TOKEN
    Sec->>Ctrl: Xác thực hợp lệ (DOCTOR/ADMIN)
    Ctrl->>Rec: recommend(request, username, isAdmin)
    Rec->>DB: Lấy ModelVersion ACTIVE (chặn DOCTOR gọi runId lạ)
    Rec->>DB: Nạp VersionedDrugMapping theo preprocessing_run_id
    Rec->>Rec: Tách inputDrugs hợp lệ & unmappedDrugs
    Rec->>DB: Truy vấn AssociationRuleEntity & DrugInteractionSignal
    Rec->>DB: Ghi RecommendationLog
    Rec-->>UI: JSON Recommendations + Metrics + TWOSIDES Provenance + Disclaimer
```

## 12. Sơ đồ kiến trúc thành phần (Component Diagram)
```mermaid
flowchart TB
    subgraph Web["Presentation Layer (SB Admin 2 + Thymeleaf + Chart.js)"]
        WebHosp["WebHospitalController"]
        WebMine["WebMiningController"]
        ApiMine["ApiMiningController (REST/AJAX)"]
    end
    subgraph Core["Service & DMML Layer"]
        Prep["DataPreprocessingService"]
        EDA["DataAnalysisService"]
        Mine["MiningService"]
        Eval["ModelEvaluationService"]
        Select["ModelSelectionService"]
        Ver["ModelVersionService"]
        Rec["RecommendationService"]
    end
    subgraph Data["Persistence & Artifacts"]
        Repo["27 Spring Data JPA Repositories"]
        DB[("XAMPP MariaDB 10.4 (32 tables)")]
        FS[("datasets/ & experiments/runs/")]
    end
    WebHosp --> Repo
    WebMine --> Prep
    WebMine --> EDA
    WebMine --> Mine
    WebMine --> Ver
    ApiMine --> Eval
    ApiMine --> Rec
    Prep --> Repo
    Prep --> FS
    Mine --> Repo
    Mine --> FS
    Eval --> Repo
    Select --> Repo
    Ver --> Repo
    Rec --> Repo
    Repo --> DB
```

## 13. Deployment Diagram (XAMPP + Spring Boot Portable)
```mermaid
flowchart LR
    User["Người dùng (http://localhost:8080)"] --> Jar["HospitalDrugMining JAR (JDK 17)"]
    Jar -- "JDBC Env: DB_HOST, DB_PORT, DB_NAME" --> MariaDB[("XAMPP MariaDB 10.4")]
    Jar -- "APP_TEMP_DIR / java.io.tmpdir" --> Tmp["Thư mục tạm OS / D:/temp"]
    CI["GitHub Actions (ubuntu-latest)"] --> MvnTest["./mvnw test (H2 MariaDB Mode)"]
```

## 14. Sơ đồ đánh giá mô hình, chống rò rỉ và 5 Baselines
```mermaid
flowchart LR
    Train["TRAIN (70% BN)"] --> Mine["Apriori / FP-Growth"]
    Val["VALIDATION (15% BN)"] --> EvalVal["Kiểm tra Retention & 6 Ranking Strategies"]
    Mine --> EvalVal
    Train --> Base["5 Baselines: Popularity, Co-oc, Jaccard, CondProb, Cosine"]
    EvalVal --> Select["ModelSelectionService (Thưởng tốc độ khi hòa điểm)"]
    Base --> EvalVal
    Select --> Test["TEST (15% BN) - Chạy 1 lần cuối + Bootstrap 95% CI"]
    Test --> Gate["Phê duyệt & Kích hoạt (Tách riêng validation/test status)"]
```

## 15. Sơ đồ đối chiếu công thức xếp hạng & cảnh báo TWOSIDES
```mermaid
flowchart TD
    Matched["Các luật khớp Antecedent tập thuốc đầu vào"] --> Filter{"Single-Consequent hay All?"}
    Filter --> Score["Tính điểm: Confidence, Lift, Lift*Conf, Conf*log(1+cnt), Composite"]
    Score --> Dedup["Tổng hợp theo thuốc đích (max score) & loại thuốc đã có"]
    Dedup --> Sig["Tra cứu DrugInteractionSignal (source_id, signal_type, confidence)"]
    Sig --> Disclaimer["Hiển thị kèm Clinical Disclaimer bắt buộc"]
```

## 16. Sơ đồ bảo mật (Security & Authorization Flow)
```mermaid
flowchart LR
    Req["HTTP Request"] --> Auth{"Đã xác thực Session / Basic?"}
    Auth -- "Chưa" --> Unauth["401 Unauthorized / Redirect /login"]
    Auth -- "Rồi" --> Csrf{"POST có CSRF / XSRF-TOKEN?"}
    Csrf -- "Thiếu" --> Forbidden["403 Forbidden"]
    Csrf -- "Đủ" --> Role{"Kiểm tra Role"}
    Role -- "ADMIN" --> AdminOp["Toàn quyền Import, Mining, Approve, Activate, Rollback"]
    Role -- "DOCTOR" --> DocOp["Quản lý BN/Đơn minh họa & Chỉ tra cứu Model ACTIVE"]
```

## 17. Sơ đồ thực nghiệm mở rộng & kiểm chứng thống kê (RQ1–RQ4)
```mermaid
flowchart TD
    Grid["experiment_grid.json (Support, Confidence, Lift)"] --> Warmup["JVM Warm-up (2 vòng)"]
    Warmup --> Bench["Multi-run Benchmark (5 vòng -> Median / IQR / Min / Max)"]
    Bench --> Equiv{"Apriori == FP-Growth? (RQ1)"}
    Equiv --> Ablation["Ablation: ADMISSION vs TEMPORAL & excludeBaseFluids (RQ2)"]
    Ablation --> Sens["Hide-1 / 10% / 30% / 50% & 5 Baselines (RQ3)"]
    Sens --> Stats["5-Fold Group CV theo subject_id & Bootstrap 95% CI"]
    Stats --> Scale["Scalability 25% / 50% / 75% / 100% (RQ4)"]
    Scale --> Export["experiments/runs/EXP-xxx/*.csv, *.json"]
```
