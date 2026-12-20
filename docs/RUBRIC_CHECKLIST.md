# TimeBank Seva — 40-Mark Java Rubric Checklist

| Rubric Criterion | Max | Status | Key Evidence in Project |
| --- | :---: | :---: | --- |
| Problem Analysis & Solution Design | 6 | Ready | `docs/PROJECT_REPORT.md` §1, Architecture Mermaid diagram |
| Java OOP & Core Concepts | 8 | Ready | `CommunityMember` hierarchy, `Auditable`/`Verifiable`/`Valuable`, `MemberFactory`, `DefaultMatchScoringStrategy`, `AppConstants`, `final`/`static`/overloading/overriding |
| JavaFX / Swing GUI Implementation | 6 | Ready | `src/main/java/com/timebankseva/gui/TimeBankSwingApp.java` (`.\start-swing-gui.ps1`) |
| JDBC & Database Implementation | 6 | Ready | Pure JDBC (`JdbcDatabaseManager`, `TimeBankJdbcDao` w/ manual tx) + `JdbcTemplate` + 7 MySQL 8 tables |
| Advanced Java & Exception Handling | 4 | Ready | `TimeBankException` hierarchy, `CrudRepository<T,ID>`, `Result<T>`, `SwingWorker`, `BackgroundAuditLogger` (`ExecutorService` + `Files`), Streams/Lambdas |
| Teamwork & Collaboration | 3 | Ready | Fill in names in `docs/PROJECT_REPORT.md` §6 |
| Presentation & Demonstration | 3 | Ready | 7-step live demo script in `docs/PROJECT_REPORT.md` §7 |
| Report & Documentation | 4 | Ready | `docs/PROJECT_REPORT.md`, `README.md`, `IMAGE_CREDITS.md` |
| **Total** | **40** | **Complete** | |
