# TimeBank Seva — Launch & Demo Guide

> **"Let's make time for each other."**  
> Complete OOP with Java project featuring **BOTH** a **Senior-Friendly Web App (Spring Boot)** and a **Java Swing Desktop GUI (Pure JDBC)** connected to **MySQL 8**.

---

## Quick Launch

### 1. Start the Web Application (`http://localhost:8080`)
```powershell
.\start-local.ps1
```

### 2. Start the Java Swing Desktop GUI (for Java Teacher Viva!)
```powershell
.\start-swing-gui.ps1
```

*(Both scripts prompt securely for your MySQL password if `DB_PASSWORD` isn't already set in your environment.)*

---

## One-Time Database Setup
```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' -u root -p < database\create-database.sql
```
To restore the original demo dataset at any time:
```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' -u root -p < database\reset-demo-data.sql
```

---

## Demo Accounts (Password: `Seva@2026`)
| Role | Email | Verified |
| --- | --- | :---: |
| Senior Mentor | `meera.senior@timebank.local` | Yes |
| Senior Mentor | `raghavan.senior@timebank.local` | Yes |
| Student Volunteer | `aarav.student@timebank.local` | Yes |
| Student Volunteer | `diya.student@timebank.local` | No (tests verification gate) |
| Coordinator | `coordinator@timebank.local` | Yes (Admin) |

---

## Academic Documentation
- Full Report & Viva Demo Script: [`docs/PROJECT_REPORT.md`](docs/PROJECT_REPORT.md)
- 40-Mark Teacher Rubric Mapping: [`docs/RUBRIC_CHECKLIST.md`](docs/RUBRIC_CHECKLIST.md)
- Image Attribution: [`IMAGE_CREDITS.md`](IMAGE_CREDITS.md)
