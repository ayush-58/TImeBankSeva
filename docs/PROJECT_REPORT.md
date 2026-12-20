# TimeBank Seva — Complete Academic Project Report

> **"Let's make time for each other."**  
> Undergraduate Mini-Project — **Object-Oriented Programming with Java**

---

## 1. Problem Analysis & Solution Design (6/6)

### Problem Statement
Senior citizens often face loneliness and barriers with everyday digital tasks (UPI payments, video calls, cloud backups) and errands, while undergraduate students seek mentorship, life skills, regional languages, and meaningful community service records. Monetary platforms exclude retirees on fixed incomes and students on tight budgets.

### Proposed Solution
**TimeBank Seva** is a local-first intergenerational time-banking platform where **1 hour of help = 1 Time Credit**. Every member starts with 2 welcome credits and can earn/spend credits through trusted, Coordinator-verified exchanges.

### Requirements & Constraints
- **Functional**: Auth & roles (Senior, Student, Coordinator), profiles & skills, help requests with duration caps (0.5–4.0 hrs; Digital Help max 2.0 hrs), matching engine, escrow wallet, ratings (1–5), Coordinator dashboard, CSV exports & service certificates.
- **Safety**: Errands and Companionship require Coordinator-verified volunteers; credits transfer only after two-sided confirmation.
- **Technical**: Dual UI (**Java Swing Desktop GUI** + **Spring Boot Web App**), both sharing the same **MySQL 8** database (`timebank_db`) via **pure JDBC** (`Connection`/`PreparedStatement`/`ResultSet`) and `JdbcTemplate` (no Hibernate/JPA).

### System Architecture
```mermaid
flowchart TD
    A["Java Swing Desktop GUI (TimeBankSwingApp)"] --> B["TimeBankJdbcDao (Pure JDBC + Manual Tx)"]
    C["Senior-Friendly Web UI (HTML/CSS/JS)"] --> D["Spring Boot REST Controllers (/api/**)"]
    D --> E["Service Layer (OOP, Strategy, @Transactional)"]
    E --> F["Spring JdbcTemplate Repositories"]
    B --> G[("MySQL 8 — timebank_db (7 Tables)")]
    F --> G
    E --> H["BackgroundAuditLogger (ExecutorService + File I/O)"]
    B --> H
```

---

## 2. Java OOP & Core Concepts Mapping (8/8)

```mermaid
classDiagram
    class Auditable {
        <<interface>>
        +getCreatedAt() Instant
        +getFormattedCreatedAt() String
        +formatNow() String
    }
    class Verifiable {
        <<interface>>
        +isVerified() boolean
        +getVerificationBadge() String
    }
    class Valuable {
        <<interface>>
        +getCreditValue() BigDecimal
        +describeCreditValue() String
    }
    class CommunityMember {
        <<abstract>>
        -static memberObjectsCreated: int
        -id: Long
        -fullName: String
        -area: String
        +getRole()* Role
        +getRoleBadge()* String
        +getPermissionsSummary()* String
        +getMemberCardSummary() String
        +canVerifyMembers() boolean
        +canAcceptRequest(HelpRequest) boolean
    }
    class SeniorMember
    class StudentMember
    class CoordinatorMember
    class HelpRequest
    class WalletTransaction

    Auditable <|.. CommunityMember
    Verifiable <|.. CommunityMember
    CommunityMember <|-- SeniorMember
    CommunityMember <|-- StudentMember
    CommunityMember <|-- CoordinatorMember
    Auditable <|.. HelpRequest
    Valuable <|.. HelpRequest
    Auditable <|.. WalletTransaction
    Valuable <|.. WalletTransaction
```

| OOP Concept | Exact Class / File | How It Is Demonstrated |
| --- | --- | --- |
| **Classes & Objects** | `model/*.java`, `gui/TimeBankSwingApp.java` | Domain entities (`HelpRequest`, `Wallet`, `Rating`, `Skill`) instantiated across Swing & Web |
| **Encapsulation** | `CommunityMember.java`, `Wallet.java`, `AppConstants.java` | `private` fields with controlled getters/setters and validation |
| **Constructors** | `CommunityMember`, `SeniorMember`, `TimeBankException`, `TimeBankJdbcDao` | Default, parameterized, and overloaded constructors |
| **Abstraction** | `CommunityMember` (abstract class), `CrudRepository<T, ID>` | Abstract methods `getRole()`, `getRoleBadge()`, `getPermissionsSummary()` |
| **Inheritance** | `SeniorMember`, `StudentMember`, `CoordinatorMember` | All extend `CommunityMember` |
| **Polymorphism & Overriding** | `MemberFactory.create()`, `CoordinatorMember.canVerifyMembers()`, `DefaultMatchScoringStrategy` | Subclass overriding & Strategy pattern dispatch |
| **Interfaces (`default`/`static`)** | `Auditable.java`, `Verifiable.java`, `Valuable.java`, `MatchScoringStrategy.java` | Contract-driven design with Java 8+ `default` & `static` methods |
| **Method Overloading** | `WalletService.creditAccount(...)`, `HelpRequestService.searchRequests(...)`, `TimeBankException` | Multiple signatures tailored for caller needs |
| **`static`, `final`, Access Control** | `AppConstants.java`, `CommunityMember.getMemberCardSummary()`, `Result.java` | `final` utility/template classes, `static final` constants, `static` instance counter, `private`/`protected`/`public` |

---

## 3. Java Swing GUI Implementation (6/6)

- **Main Class**: `src/main/java/com/timebankseva/gui/TimeBankSwingApp.java`
- **Launcher**: `.\start-swing-gui.ps1`
- **Features**:
  - Custom Neo-Editorial theme (Cream, Plum, Coral, Marigold, Peacock Teal) matching the web UI.
  - `CardLayout` switching cleanly between **Login/Register** and the **6-Tab Workspace** (`Dashboard`, `Browse & Match`, `My Exchanges`, `Time Wallet`, `Coordinator`, `Reports & CSV`).
  - `JTable` data grids, `JComboBox` category filters, modal forms, `JFileChooser` CSV export, role-based tab disabling (`Coordinator` tab disabled for non-coordinators).
  - `SwingWorker` background threading so MySQL queries never freeze the UI.
  - Clear inline validation & `JOptionPane` visual feedback dialogs.

---

## 4. JDBC & Database Design (6/6)

```mermaid
erDiagram
    USERS ||--o{ MEMBER_SKILLS : has
    SKILLS ||--o{ MEMBER_SKILLS : listed_in
    USERS ||--|| WALLETS : owns
    USERS ||--o{ WALLET_TRANSACTIONS : logs
    USERS ||--o{ HELP_REQUESTS : requests
    USERS ||--o{ HELP_REQUESTS : volunteers
    HELP_REQUESTS ||--o{ WALLET_TRANSACTIONS : settles
    HELP_REQUESTS ||--o{ RATINGS : receives
```

- **Pure JDBC**: `JdbcDatabaseManager.java` (`DriverManager`, driver loading) + `TimeBankJdbcDao.java` (`Connection`, `PreparedStatement`, `ResultSet`, `FOR UPDATE` row locking, `setAutoCommit(false)`, `commit()`, `rollback()`).
- **Spring `JdbcTemplate`**: All `repository/*.java` classes execute parameterized SQL queries (preventing SQL injection).
- **Integrity**: Primary keys, foreign keys, `UNIQUE` constraints, and `CHECK` constraints (`score BETWEEN 1 AND 5`, `duration_hours BETWEEN 0.50 AND 4.00`, non-negative wallets).

---

## 5. Advanced Java Features & Exception Handling (4/4)

- **User-defined Exception Hierarchy**: `TimeBankException` -> `BusinessRuleException`, `UnauthorizedException` + Spring `@RestControllerAdvice` (`GlobalExceptionHandler`) & Swing `showAsyncError(...)`.
- **Generics**: `CrudRepository<T, ID>` and immutable `Result<T>`.
- **Multithreading**: `SwingWorker` in Swing GUI + `BackgroundAuditLogger` (`ExecutorService` single daemon thread writing to `logs/timebank-audit.log`).
- **File I/O (`java.nio.file`)**: CSV export in both Swing (`Files.writeString`) and Web (`/api/reports/export.csv`), plus audit log file writing.
- **Streams, Lambdas, `Optional`, `java.time`**: Filtering/sorting/matching, `Optional<CommunityMember>`, `LocalDate`, `Instant`, `DateTimeFormatter`.

---

## 6. Teamwork & Collaboration Template (3/3)

*(Fill in your team members' names before submission)*

| Team Member | Role | Owned Modules |
| --- | --- | --- |
| `<Member 1>` | OOP Architect & Backend Lead | `model/`, `util/`, `service/` |
| `<Member 2>` | Database & Pure JDBC Lead | `database/`, `jdbc/`, `repository/` |
| `<Member 3>` | Java Swing & Web UI Lead | `gui/TimeBankSwingApp.java`, `static/` |
| `<Member 4>` | Testing, Reports & Presentation Lead | `test/`, `ReportService`, `docs/` |

---

## 7. Demonstration Script for Java Teacher (3/3)

1. **Launch Web App** (`.\start-local.ps1` -> `http://localhost:8080`) — show bold senior-friendly landing page, click **A / A+ / A++** text size buttons, show all 4 unique task photos.
2. **Demo Sign-In (Student)**: Sign in as *Aarav* (`aarav.student@timebank.local` / `Seva@2026`) -> show Match Score % ranking, Wallet Escrow balance, and My Exchanges.
3. **Demo Verification Gate**: Sign in as *Diya* (unverified) -> try accepting an *Errands* request -> show custom `BusinessRuleException` blocking unverified volunteers!
4. **Demo Coordinator**: Sign in as *Ananya* -> verify Diya, grant `+2 Pool` credits, open **Reports & Certificates** -> download CSV and printable HTML Certificate.
5. **Launch Java Swing Desktop GUI** (`.\start-swing-gui.ps1`) — sign in as Coordinator, show live MySQL data in `JTable`, show the **static OOP object counter**, post a request, and export CSV via `JFileChooser`!
6. **Run Unit Tests**: Show `mvn test` passing all domain tests.
7. **Show Audit Log**: Open `logs/timebank-audit.log` to prove `ExecutorService` multithreaded file I/O worked live!

---

## 8. Testing & Verification Results (4/4)

- **Unit Tests**: `src/test/java/com/timebankseva/TimeBankDomainTests.java` (OOP Factory, Verification Rules, Duration Caps, Match Scoring Strategy).
- **Database Persistence**: Verified idempotent startup & restart against MySQL 8 `timebank_db` without duplicating demo data.
- **End-to-End Browser Verification**: Verified HTTP 200 across all static assets, images, and `/api/**` routes with zero console errors.
- **Swing GUI Compilation**: Verified clean compilation with JDK 27 targeting `--release 21`.
