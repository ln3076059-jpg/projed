# SƠ ĐỒ KIẾN TRÚC VÀ THIẾT KẾ HỆ THỐNG (MERMAID)

## 1. Use Case Diagram
```mermaid
flowchart LR
    Admin["Quản trị viên (ADMIN)"]
    Doctor["Bác sĩ (DOCTOR)"]
    UC1(["Đăng nhập & Phân quyền"])
    UC2(["Quản lý Dataset MIMIC-III"])
    UC3(["Phân tích EDA & Tiền xử lý"])
    UC4(["Chạy Apriori / FP-Growth"])
    UC5(["Đánh giá Validation/Test & Kích hoạt Mô hình"])
    UC6(["Quản lý Bệnh nhân, Thuốc, Đơn thuốc minh họa"])
    UC7(["Phân tích tổ hợp thuốc & Tra cứu luật"])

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
    B1["1. Business Understanding<br/>Xác định bài toán & phạm vi"] --> B2["2. Data Understanding<br/>MIMIC-III Demo & EDA"]
    B2 --> B3["3. Data Preparation<br/>Làm sạch, chuẩn hóa, tạo giao dịch,<br/>chia theo SUBJECT_ID"]
    B3 --> B4["4. Modeling<br/>Apriori & FP-Growth"]
    B4 --> B5["5. Evaluation<br/>Validation/Test, Masked-Item,<br/>So sánh & Chọn mô hình"]
    B5 --> B6["6. Deployment<br/>Spring Boot + MariaDB +<br/>Tra cứu tổ hợp thuốc"]
    B5 -. "Tinh chỉnh ngưỡng" .-> B4
    B3 -. "Kiểm tra chất lượng" .-> B2
```

## 3. Activity Diagram - Quy trình tiền xử lý dữ liệu
```mermaid
flowchart TD
    S["Đọc tệp PRESCRIPTIONS.csv"] --> V["Kiểm tra cột bắt buộc & kiểu dữ liệu"]
    V --> F1{"Thiếu subject_id / hadm_id / tên thuốc?"}
    F1 -- "Có" --> R1["Gắn cờ loại bỏ + ghi lý do"]
    F1 -- "Không" --> F2{"drug_type = BASE & bật lọc dung môi?"}
    F2 -- "Có" --> R2["Loại bỏ dung môi pha truyền"]
    F2 -- "Không" --> F3{"enddate < startdate?"}
    F3 -- "Có" --> R3["Loại bỏ khoảng thời gian bất thường"]
    F3 -- "Không" --> N["Chuẩn hóa chữ hoa, khoảng trắng, ưu tiên generic"]
    N --> D{"Bản ghi trùng lặp?"}
    D -- "Có" --> R4["Loại bỏ bản ghi trùng"]
    D -- "Không" --> M["Gán mã thuốc D0001..Dxxxx & Chia 70/15/15 theo SUBJECT_ID"]
    M --> TX["Tạo giao dịch Admission / Temporal & Xuất CSV/TXT"]
```

## 4. Lưu đồ thuật toán Apriori
```mermaid
flowchart TD
    A0["Đầu vào: Tập giao dịch T, MinSupport, MinConfidence, MinLift, MaxSize"] --> A1["Quét T đếm tần suất từng item -> Lọc L1 >= minCount"]
    A1 --> A2["k = 2"]
    A2 --> A3{"L_{k-1} rỗng hoặc k > MaxSize?"}
    A3 -- "Có" --> A7["Tổng hợp Frequent Itemsets"]
    A3 -- "Không" --> A4["CandidateGenerator: Ghép L_{k-1} & Cắt tỉa tập con không phổ biến -> Ck"]
    A4 --> A5["SupportCalculator: Quét T đếm support của Ck"]
    A5 --> A6["Lọc các ứng viên >= minCount -> Lk; k = k + 1"]
    A6 --> A3
    A7 --> A8["AssociationRuleGenerator: Sinh luật X -> Y, tính Support, Confidence, Lift, Leverage, Conviction"]
```

## 5. Lưu đồ thuật toán FP-Growth
```mermaid
flowchart TD
    F0["Đầu vào: Tập giao dịch T, MinSupport, MaxSize"] --> F1["Quét T lần 1: Đếm item phổ biến & sắp xếp giảm dần"]
    F1 --> F2["Quét T lần 2: Chèn các item phổ biến vào FP-Tree & liên kết HeaderTable"]
    F2 --> F3["Duyệt ngược HeaderTable (tần suất tăng dần)"]
    F3 --> F4["Tạo mẫu hậu tố mới & lưu Itemset"]
    F4 --> F5{"Độ dài mẫu < MaxSize?"}
    F5 -- "Có" --> F6["Trích xuất Conditional Pattern Base & dựng Conditional FP-Tree"]
    F6 --> F7{"Conditional FP-Tree khác rỗng?"}
    F7 -- "Có" --> F3
    F7 -- "Không" --> F8["Chuyển sang item tiếp theo"]
    F5 -- "Không" --> F8
    F8 --> F9["AssociationRuleGenerator: Sinh & lọc luật kết hợp"]
```

## 6. Class Diagram - Module khai phá dữ liệu (DMML)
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
    class AssociationRuleGenerator {
        +generateRules(itemsets, totalTx, config) List~AssociationRule~
    }
    class MiningService {
        -algorithms Map~String, AssociationMiningAlgorithm~
        +executeMiningRun(runId) MiningRun
    }
    AssociationMiningAlgorithm <|.. AprioriAlgorithm
    AssociationMiningAlgorithm <|.. FPGrowthAlgorithm
    MiningService --> AssociationMiningAlgorithm
    AprioriAlgorithm --> AssociationRuleGenerator
    FPGrowthAlgorithm --> AssociationRuleGenerator
```

## 7. ER Diagram (Cơ sở dữ liệu MariaDB `hospital_drug_mining`)
```mermaid
erDiagram
    USERS ||--o{ PRESCRIPTIONS : prescribes
    PATIENTS ||--o{ ADMISSIONS : has
    ADMISSIONS ||--o{ PRESCRIPTIONS : contains
    PRESCRIPTIONS ||--o{ PRESCRIPTION_DETAILS : has
    DRUGS ||--o{ PRESCRIPTION_DETAILS : referenced_in

    DATASETS ||--o{ RAW_PRESCRIPTIONS : stores
    DATASETS ||--o{ CLEANED_PRESCRIPTIONS : cleans
    DATASETS ||--o{ DRUG_MAPPINGS : maps
    DATASETS ||--o{ MINING_TRANSACTIONS : builds
    MINING_TRANSACTIONS ||--o{ MINING_TRANSACTION_ITEMS : contains
    DATASETS ||--o{ MINING_RUNS : runs
    MINING_RUNS ||--o{ FREQUENT_ITEMSETS : discovers
    MINING_RUNS ||--o{ ASSOCIATION_RULES : generates
    ASSOCIATION_RULES ||--o{ ASSOCIATION_RULE_ITEMS : decomposes
    MINING_RUNS ||--o{ EVALUATION_RESULTS : evaluated_by
    MINING_RUNS ||--o{ MODEL_VERSIONS : packaged_into
    MODEL_VERSIONS ||--o{ RECOMMENDATION_LOGS : logged_by
```

## 8. Sequence Diagram - Phân tích tổ hợp thuốc
```mermaid
sequenceDiagram
    actor Doctor as Bác sĩ
    participant UI as Web UI (/recommendations)
    participant Ctrl as ApiMiningController
    participant Rec as RecommendationService
    participant DB as MariaDB (Active Model + Rules + TWOSIDES)

    Doctor->>UI: Chọn 1..N thuốc và nhấn Tra cứu
    UI->>Ctrl: POST /api/recommendations
    Ctrl->>Rec: recommend(selectedDrugs, username)
    Rec->>DB: Lấy ModelVersion đang is_active = true
    Rec->>DB: Truy vấn AssociationRules của miningRunId
    Rec->>Rec: Lọc luật (Antecedent subset of Input) & xếp hạng (Lift * Confidence)
    Rec->>DB: Kiểm tra DrugInteractionSignal (TWOSIDES)
    Rec->>DB: Ghi RecommendationLog
    Rec-->>Ctrl: RecommendationResponseDto + ClinicalDisclaimer
    Ctrl-->>UI: Hiển thị thuốc đồng xuất hiện, chỉ số & cảnh báo tham khảo
```

## 9. Component Diagram
```mermaid
flowchart TB
    subgraph Presentation["Presentation Layer (Thymeleaf + Bootstrap 5 + Chart.js)"]
        WebCtrl["Web Controllers"]
        RestCtrl["REST API Controllers"]
    end
    subgraph Business["Business & DMML Layer"]
        HospSvc["HospitalService"]
        PrepSvc["DataPreprocessingService"]
        EdaSvc["DataAnalysisService"]
        MineSvc["MiningService (Apriori / FP-Growth)"]
        EvalSvc["ModelEvaluationService"]
        RecSvc["RecommendationService"]
    end
    subgraph Data["Data Access & Storage"]
        JPA["Spring Data JPA Repositories"]
        MariaDB[("XAMPP MariaDB (hospital_drug_mining)")]
        Files[("datasets/ & experiments/")]
    end
    WebCtrl --> HospSvc
    WebCtrl --> PrepSvc
    WebCtrl --> MineSvc
    WebCtrl --> RecSvc
    RestCtrl --> PrepSvc
    RestCtrl --> EdaSvc
    RestCtrl --> MineSvc
    RestCtrl --> EvalSvc
    RestCtrl --> RecSvc
    HospSvc --> JPA
    PrepSvc --> JPA
    PrepSvc --> Files
    MineSvc --> JPA
    MineSvc --> Files
    EvalSvc --> JPA
    RecSvc --> JPA
    JPA --> MariaDB
```

## 10. Deployment Diagram
```mermaid
flowchart LR
    Browser["Trình duyệt người dùng<br/>(HTTP localhost:8080)"] --> SpringBoot["Spring Boot Embedded Tomcat<br/>JDK 17 | HospitalDrugMining.jar"]
    SpringBoot -- "JDBC (MariaDB Connector/J)<br/>localhost:3306" --> MariaDB[("XAMPP MariaDB 10.4<br/>hospital_drug_mining")]
    AdminBrowser["Trình duyệt Quản trị DB<br/>(localhost/phpmyadmin)"] --> Apache["XAMPP Apache + phpMyAdmin"]
    Apache --> MariaDB
```

## 11. Sơ đồ đánh giá mô hình (Evaluation Flow)
```mermaid
flowchart LR
    Train["Tập TRAIN (70% BN)"] --> Mine["Khai phá Apriori / FP-Growth"]
    Mine --> Rules["Tập luật ứng viên"]
    Val["Tập VALIDATION (15% BN)"] --> MaskVal["Kiểm chứng luật & Masked-Item Eval (K=3,5,10)"]
    Rules --> MaskVal
    MaskVal --> Select["So sánh với Baseline (Popularity, Co-occurrence) & Chọn mô hình"]
    Select --> Test["Tập TEST (15% BN): Đánh giá cuối cùng 1 lần"]
    Test --> Activate["Kích hoạt ModelVersion hoạt động"]
```

## 12. Sơ đồ tích hợp mô hình vào chức năng phân tích tổ hợp thuốc
```mermaid
flowchart TD
    Input["Danh sách thuốc bác sĩ chọn"] --> Map["Ánh xạ sang mã chuẩn hóa Dxxxx"]
    Map --> Match["Tìm luật có Antecedent ⊆ Tập thuốc chọn<br/>và Consequent ∉ Tập thuốc chọn"]
    Match --> Found{"Tìm thấy luật phù hợp?"}
    Found -- "Không" --> Empty["Thông báo: Không đủ dữ liệu luật kết hợp"]
    Found -- "Có" --> Rank["Tổng hợp, khử trùng lặp & xếp hạng theo Lift × Confidence"]
    Rank --> Warn["Đối chiếu tín hiệu TWOSIDES tham khảo"]
    Warn --> Show["Hiển thị Support, Confidence, Lift, Nguồn dữ liệu & Giới hạn diễn giải"]
```

## 13. Sơ đồ so sánh phương pháp tạo giao dịch
```mermaid
flowchart LR
    Cleaned["Dữ liệu đơn thuốc đã làm sạch"] --> M1["Phương pháp 1: Admission-based<br/>Nhóm toàn bộ thuốc theo HADM_ID"]
    Cleaned --> M2["Phương pháp 2: Temporal Window<br/>Nhóm theo HADM_ID + Ngày hiệu lực chồng lấn"]
    M1 --> Exp["Thực nghiệm so sánh số giao dịch, số luật & độ ổn định"]
    M2 --> Exp
```
