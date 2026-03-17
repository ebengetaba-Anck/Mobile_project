# ACADEMIX — Academic Management System
### Technical Documentation v1.0
---

## TABLE OF CONTENTS

1. [Overview](#1-overview)
2. [System Requirements](#2-system-requirements)
3. [Project Structure](#3-project-structure)
4. [Architecture](#4-architecture)
5. [Data Model](#5-data-model)
6. [Database Layer](#6-database-layer)
7. [Repository Layer](#7-repository-layer)
8. [Service Layer](#8-service-layer)
9. [CLI Interface](#9-cli-interface)
10. [Export Module](#10-export-module)
11. [Build & Dependencies](#11-build--dependencies)
12. [Quick Start — Test Data Population Script](#12-quick-start--test-data-population-script)
13. [User Workflow & Expected Output](#13-user-workflow--expected-output)
14. [Grade Mapping Reference](#14-grade-mapping-reference)

---

## 1. OVERVIEW

ACADEMIX is a JVM-based command-line application written in **Kotlin**, designed for academic grade management. It provides full CRUD operations on students, classes, subjects, and grades, computes weighted averages, generates ranked results, and exports data to Excel (`.xlsx`).

The application operates on a **local SQLite database** that is automatically provisioned on first launch. No external database server, no configuration file, no manual setup required.

---

## 2. SYSTEM REQUIREMENTS

| Component     | Requirement                        |
|---------------|------------------------------------|
| JDK           | OpenJDK 17+ (tested on OpenJDK 25) |
| Build Tool    | Gradle 9.x (wrapper included)      |
| OS            | Linux / macOS / Windows            |
| Python        | 3.8+ (optional, for seed script)   |
| Disk Space    | ~50 MB (JARs + DB)                 |

---

## 3. PROJECT STRUCTURE

```
application_console/
├── app/
│   ├── build.gradle.kts                    # App module dependencies & entrypoint
│   └── src/main/kotlin/academix/
│       ├── cli/
│       │   ├── Main.kt                     # Entrypoint — wires all dependencies
│       │   ├── AcademixCLI.kt              # Main CLI controller (all menus)
│       │   ├── Ansi.kt                     # ANSI color/style constants & helpers
│       │   ├── Prompt.kt                   # User input utilities
│       │   └── TablePrinter.kt             # Dynamic ASCII table renderer
│       ├── database/
│       │   └── DatabaseManager.kt          # DB connection + schema bootstrap
│       ├── export/
│       │   └── ExcelExporter.kt            # Apache POI Excel export
│       ├── models/
│       │   ├── AcademicClass.kt            # Data class: Class entity
│       │   ├── Student.kt                  # Data class: Student entity
│       │   ├── Subject.kt                  # Data class: Subject entity
│       │   └── Grade.kt                    # Data class: Grade + StudentResult
│       ├── repository/
│       │   ├── ClassRepository.kt          # CRUD for classes table
│       │   ├── StudentRepository.kt        # CRUD for students table
│       │   ├── SubjectRepository.kt        # CRUD for subjects table
│       │   └── GradeRepository.kt          # CRUD + upsert for grades table
│       └── services/
│           ├── GradeCalculator.kt          # Weighted average computation
│           ├── GradeMapper.kt              # Numeric average → letter grade
│           └── RankingService.kt           # Full ranking computation pipeline
├── utils/
│   └── src/main/kotlin/Utilities.kt        # Shared utility functions
├── gradle/
│   ├── libs.versions.toml                  # Centralized dependency versions
│   └── wrapper/                            # Gradle wrapper binaries
├── populate_db.py                          # Python seed script for test data
├── academix.db                             # SQLite database (auto-generated)
├── settings.gradle.kts
└── gradlew                                 # Gradle wrapper entrypoint
```

---

## 4. ARCHITECTURE

ACADEMIX follows a **layered architecture** with strict separation of concerns:

```
┌─────────────────────────────────────────┐
│              CLI Layer                  │
│  AcademixCLI.kt — menus, I/O, display  │
└────────────────────┬────────────────────┘
                     │
┌────────────────────▼────────────────────┐
│            Service Layer                │
│  RankingService, GradeCalculator,       │
│  GradeMapper                            │
└────────────────────┬────────────────────┘
                     │
┌────────────────────▼────────────────────┐
│           Repository Layer              │
│  ClassRepository, StudentRepository,    │
│  SubjectRepository, GradeRepository     │
└────────────────────┬────────────────────┘
                     │
┌────────────────────▼────────────────────┐
│           Database Layer                │
│  DatabaseManager (Exposed ORM + SQLite) │
└─────────────────────────────────────────┘
```

**Dependency injection** is performed manually in `Main.kt` — all repositories and services are instantiated once and passed down to `AcademixCLI`.

---

## 5. DATA MODEL

### Entity Relationship Diagram

```
┌──────────┐       ┌──────────┐       ┌──────────┐
│ classes  │       │ students │       │ subjects │
├──────────┤       ├──────────┤       ├──────────┤
│ id (PK)  │◄──┐  │ id (PK)  │  ┌───►│ id (PK)  │
│ name     │   └──│ class_id │  │    │ name     │
└──────────┘      │ first_name│  │    │coefficient│
                  │ last_name │  │    └──────────┘
                  └─────┬─────┘  │
                        │        │
                  ┌─────▼────────┴──┐
                  │     grades      │
                  ├─────────────────┤
                  │ id (PK)         │
                  │ student_id (FK) │
                  │ subject_id (FK) │
                  │ score           │
                  │ UNIQUE(student_id, subject_id)
                  └─────────────────┘
```

### Table Definitions

**classes**
| Column | Type         | Constraints          |
|--------|--------------|----------------------|
| id     | INTEGER      | PK, AUTOINCREMENT    |
| name   | VARCHAR(100) | NOT NULL, UNIQUE     |

**students**
| Column     | Type         | Constraints                        |
|------------|--------------|------------------------------------|
| id         | INTEGER      | PK, AUTOINCREMENT                  |
| first_name | VARCHAR(100) | NOT NULL                           |
| last_name  | VARCHAR(100) | NOT NULL                           |
| class_id   | INTEGER      | FK → classes.id ON DELETE CASCADE  |

**subjects**
| Column      | Type         | Constraints       |
|-------------|--------------|-------------------|
| id          | INTEGER      | PK, AUTOINCREMENT |
| name        | VARCHAR(100) | NOT NULL, UNIQUE  |
| coefficient | DOUBLE       | NOT NULL          |

**grades**
| Column     | Type    | Constraints                          |
|------------|---------|--------------------------------------|
| id         | INTEGER | PK, AUTOINCREMENT                    |
| student_id | INTEGER | FK → students.id ON DELETE CASCADE   |
| subject_id | INTEGER | FK → subjects.id ON DELETE CASCADE   |
| score      | DOUBLE  | NOT NULL, range [0.0 – 100.0]        |
|            |         | UNIQUE(student_id, subject_id)       |

---

## 6. DATABASE LAYER

### Auto-provisioning

`DatabaseManager.kt` is the sole entry point for database initialization. It is called once at application startup from `Main.kt`.

```kotlin
object DatabaseManager {
    fun init(path: String = "academix.db") {
        Database.connect("jdbc:sqlite:$path", driver = "org.sqlite.JDBC")
        transaction {
            connection.prepareStatement("PRAGMA foreign_keys = ON", false).executeUpdate()
            SchemaUtils.createMissingTablesAndColumns(Classes, Students, Subjects, Grades)
        }
    }
}
```

**Behavior on first launch:**
- SQLite creates the file `academix.db` in the working directory (default: project root).
- `SchemaUtils.createMissingTablesAndColumns()` introspects the Exposed table objects and issues `CREATE TABLE IF NOT EXISTS` statements.
- `PRAGMA foreign_keys = ON` enforces referential integrity (cascade deletes).

**Behavior on subsequent launches:**
- The existing `academix.db` file is reused.
- `createMissingTablesAndColumns` is idempotent — it only adds missing tables or columns, never drops existing data.

**Database file location:**
```
<project_root>/academix.db
```

### ORM: JetBrains Exposed

The application uses **Exposed DSL** (not DAO) for all database operations. Table schemas are defined as Kotlin `object` singletons in `DatabaseManager.kt`:

```kotlin
object Grades : Table("grades") {
    val studentId = integer("student_id").references(Students.id, onDelete = ReferenceOption.CASCADE)
    val subjectId = integer("subject_id").references(Subjects.id, onDelete = ReferenceOption.CASCADE)
    val score     = double("score")
    init { uniqueIndex(studentId, subjectId) }
}
```

---

## 7. REPOSITORY LAYER

Each repository encapsulates all SQL operations for its entity. All operations are wrapped in Exposed `transaction {}` blocks, ensuring atomicity.

### ClassRepository
| Method          | Description                              |
|-----------------|------------------------------------------|
| `findAll()`     | Returns all classes                      |
| `findById(id)`  | Returns class by PK, null if not found   |
| `findByName(n)` | Returns class by unique name             |
| `insert(name)`  | Inserts new class, returns created entity|
| `update(id, n)` | Updates class name, returns success bool |
| `delete(id)`    | Deletes class + cascades to students     |

### StudentRepository
| Method                          | Description                          |
|---------------------------------|--------------------------------------|
| `findAll()`                     | Returns all students                 |
| `findById(id)`                  | Returns student by PK                |
| `findByClass(classId)`          | Returns all students in a class      |
| `insert(firstName, lastName, classId)` | Inserts new student           |
| `update(id, firstName, lastName, classId)` | Updates student fields    |
| `delete(id)`                    | Deletes student + cascades to grades |

### SubjectRepository
| Method                      | Description                              |
|-----------------------------|------------------------------------------|
| `findAll()`                 | Returns all subjects                     |
| `findById(id)`              | Returns subject by PK                    |
| `insert(name, coefficient)` | Inserts new subject                      |
| `update(id, name, coeff)`   | Updates subject name and coefficient     |
| `delete(id)`                | Deletes subject + cascades to grades     |

### GradeRepository
| Method                          | Description                                        |
|---------------------------------|----------------------------------------------------|
| `findByStudent(studentId)`      | Returns all grades for a student                   |
| `upsert(studentId, subjectId, score)` | Insert or update grade (enforces uniqueness) |
| `deleteByStudent(studentId)`    | Deletes all grades for a student                   |

The `upsert` operation checks for an existing `(student_id, subject_id)` pair before deciding to INSERT or UPDATE, respecting the unique constraint.

---

## 8. SERVICE LAYER

### GradeCalculator

Computes the **weighted average** for a student across all their graded subjects:

```
Average = Σ(score_i × coefficient_i) / Σ(coefficient_i)
```

Subjects with no grade for the student are excluded from both numerator and denominator. Returns `0.0` if no grades exist.

### GradeMapper

Maps a numeric average (0–100 scale) to an Anglo-Saxon letter grade:

| Range       | Grade |
|-------------|-------|
| ≥ 90        | A     |
| ≥ 85        | A-    |
| ≥ 80        | B+    |
| ≥ 75        | B     |
| ≥ 70        | B-    |
| ≥ 65        | C+    |
| ≥ 60        | C     |
| ≥ 55        | D+    |
| ≥ 50        | D     |
| < 50        | F     |

### RankingService

Orchestrates the full ranking pipeline:

1. Fetches all students, subjects, classes from their respective repositories.
2. For each student, fetches their grades and computes the weighted average via `GradeCalculator`.
3. Builds a `StudentResult` object containing rank, student info, class name, average, letter grade, and per-subject score map.
4. Sorts results by descending average.
5. Assigns final rank indices (1-based).

Returns `List<StudentResult>` sorted from highest to lowest average.

---

## 9. CLI INTERFACE

### Entrypoint — Main.kt

```kotlin
fun main() {
    AnsiConsole.systemInstall()   // Enable ANSI colors on all platforms
    DatabaseManager.init()        // Bootstrap DB (auto-create if absent)

    // Manual dependency injection
    val classRepo   = ClassRepository()
    val studentRepo = StudentRepository()
    val subjectRepo = SubjectRepository()
    val gradeRepo   = GradeRepository()
    val ranking     = RankingService(studentRepo, subjectRepo, gradeRepo, classRepo)
    val exporter    = ExcelExporter(subjectRepo)

    AcademixCLI(classRepo, studentRepo, subjectRepo, gradeRepo, ranking, exporter).run()
    AnsiConsole.systemUninstall()
}
```

### Menu Structure

```
MAIN MENU
├── 1 — Manage Students
│   ├── 1 — List Students
│   ├── 2 — Add Student
│   ├── 3 — Edit Student
│   └── 4 — Delete Student
├── 2 — Manage Classes
│   ├── 1 — List Classes
│   ├── 2 — Add Class
│   ├── 3 — Edit Class
│   └── 4 — Delete Class
├── 3 — Manage Subjects
│   ├── 1 — List Subjects
│   ├── 2 — Add Subject
│   ├── 3 — Edit Subject
│   └── 4 — Delete Subject
├── 4 — Enter Grades
├── 5 — View Grades
├── 6 — Show Ranking
├── 7 — Export to Excel
└── 0 — Quit
```

### Mandatory Setup Order

The following order must be respected due to foreign key constraints:

```
1. Create at least one Class
2. Create at least one Subject (with coefficient)
3. Add Students (assigned to a Class)
4. Enter Grades (per student, per subject)
```

Attempting to add a student before any class exists will produce:
```
✘ No classes available. Add a class first.
```

### TablePrinter

`TablePrinter.kt` renders dynamic ASCII tables. It correctly handles ANSI escape codes by stripping them before computing column widths, preventing misalignment caused by invisible color characters.

```
  +------+------------+------------+--------------+---------+-------+
  | Rank | Last Name  | First Name | Class        | Average | Grade |
  +------+------------+------------+--------------+---------+-------+
  | 🥇   | Kettani    | Nadia      | Terminale ES | 85.30   | A-    |
  +------+------------+------------+--------------+---------+-------+
```

---

## 10. EXPORT MODULE

`ExcelExporter.kt` uses **Apache POI (XSSF)** to generate `.xlsx` files.

### Output Format

| Column(s)         | Content                                      |
|-------------------|----------------------------------------------|
| Rank              | Integer rank (1-based)                       |
| Last Name         | Student last name                            |
| First Name        | Student first name                           |
| Class             | Class name                                   |
| Subject N (×coef) | Score for each subject (one column per subject) |
| Average           | Weighted average, formatted `0.00`           |
| Grade             | Letter grade                                 |

- Header row: dark blue background, white bold text.
- Alternating row colors for readability.
- All columns auto-sized.
- Missing grades displayed as `—`.

### Usage

From the main menu, select option `7`. Enter the output path or press Enter for the default:
```
Output file path [academix_results.xlsx]:
```

---

## 11. BUILD & DEPENDENCIES

### Run the application

```bash
./gradlew :app:run
```

### Build a fat JAR

```bash
./gradlew :app:jar
```

### Dependency Matrix

| Library                          | Version  | Purpose                          |
|----------------------------------|----------|----------------------------------|
| `org.jetbrains.exposed:exposed-core` | 0.52.0 | ORM DSL core                  |
| `org.jetbrains.exposed:exposed-jdbc` | 0.52.0 | JDBC transport for Exposed     |
| `org.xerial:sqlite-jdbc`         | 3.46.1.3 | SQLite JDBC driver               |
| `org.apache.poi:poi`             | 5.3.0    | Excel base library               |
| `org.apache.poi:poi-ooxml`       | 5.3.0    | Excel `.xlsx` (XSSF) support     |
| `org.fusesource.jansi:jansi`     | 2.4.1    | Cross-platform ANSI color output |
| `kotlin`                         | 2.3.0    | Language runtime                 |

---

## 12. QUICK START — TEST DATA POPULATION SCRIPT

`populate_db.py` is a standalone Python 3 script that seeds the database with realistic test data. It requires no external Python dependencies — only the standard library.

### Prerequisites

The application must be launched at least once before running the script, so that `academix.db` and its schema are created.

```bash
./gradlew :app:run   # First launch — creates academix.db
# Press 0 to quit immediately
python3 populate_db.py
```

### What the script inserts

| Entity   | Count | Details                                                    |
|----------|-------|------------------------------------------------------------|
| Classes  | 7     | Terminale S1/S2, Terminale ES, Première S/L, Seconde A/B   |
| Subjects | 10    | Maths (×4), Physique (×3), SVT (×3), Français (×3), etc.  |
| Students | 50    | Random first/last names from Moroccan name pool            |
| Grades   | ~400  | 60–100% subject coverage per student, scores on 0–100 scale|

### Score distribution

| Range     | Probability | Letter Grade |
|-----------|-------------|--------------|
| 85 – 95   | 20%         | A- to A      |
| 70 – 85   | 70%         | B- to B+     |
| 50 – 70   | 10%         | D to C       |

### Execution

```bash
python3 populate_db.py
```

Expected output:
```
🎓 Remplissage de la base de données Academix
==================================================
✔ Base de données vidée
✔ 7 classes ajoutées
✔ 10 matières ajoutées
✔ 50 étudiants ajoutés
✔ 392 notes ajoutées (échelle 0-100)
==================================================
✅ Base de données remplie avec succès!
```

> **Warning:** The script clears all existing data before inserting. Do not run it on a production database.

---

## 13. USER WORKFLOW & EXPECTED OUTPUT

### Option 1 — Manage Students → List

```
  📋 STUDENT LIST

  +----+------------+------------+--------------+
  | ID | Last Name  | First Name | Class        |
  +----+------------+------------+--------------+
  | 1  | Kettani    | Nadia      | Terminale ES |
  | 2  | Alaoui     | Bilal      | Terminale S1 |
  +----+------------+------------+--------------+
```

### Option 1 — Manage Students → Add

```
  ➕ ADD NEW STUDENT
  ─────────────────────────────────────────
  Available classes: [1] Terminale S1 [2] Terminale S2 ...

  First name: Mohamed
  Last name: Alaoui
  Class ID: 1

  ✔ Student added successfully! 🎉
```

### Option 3 — Manage Subjects → Add

```
  ➕ ADD NEW SUBJECT
  ─────────────────────────────────────────

  Subject name: Mathématiques
  Coefficient: 4.0

  ✔ Subject added successfully! 📚
```

### Option 4 — Enter Grades

```
  ✏️  ENTERING GRADES
  ─────────────────────────────────────────
  Student: Mohamed Alaoui

  Enter a score (0–100) for each subject, or leave blank to skip.

  Mathématiques (coeff 4.0): 87.5
  Physique-Chimie (coeff 3.0): 72.0
  Anglais (coeff 2.0):           ← blank = skip

  ✔ Grades saved successfully! 📝
```

### Option 5 — View Grades

```
  📊 GRADES FOR: Mohamed Alaoui

  +------------------+-------------+-------+
  | Subject          | Coefficient | Score |
  +------------------+-------------+-------+
  | Mathématiques    | 4.0         | 87.5  |
  | Physique-Chimie  | 3.0         | 72.0  |
  +------------------+-------------+-------+
```

### Option 6 — Show Ranking

```
  ╔════════════════════════════════════════════════╗
  ║          🏆 ACADEMIC RANKING 🏆                ║
  ╚════════════════════════════════════════════════╝

  +------+------------+------------+--------------+---------+-------+
  | Rank | Last Name  | First Name | Class        | Average | Grade |
  +------+------------+------------+--------------+---------+-------+
  | 🥇   | Kettani    | Nadia      | Terminale ES | 91.20   | A     |
  | 🥈   | Alaoui     | Nadia      | Première L   | 88.50   | A-    |
  | 🥉   | Lazrak     | Amine      | Seconde B    | 85.10   | A-    |
  | 4    | El Amrani  | Samir      | Terminale ES | 82.30   | B+    |
  +------+------------+------------+--------------+---------+-------+
```

### Option 7 — Export to Excel

```
  📤 EXPORT TO EXCEL
  ─────────────────────────────────────────

  Output file path [academix_results.xlsx]: /home/user/results.xlsx

  ✔ Exported successfully! 🎉
  📁 File: /home/user/results.xlsx
```

The generated `.xlsx` file contains one sheet `Results` with:
- One column per subject (labeled with name and coefficient)
- Weighted average and letter grade in the last two columns
- Dark blue header row, alternating row shading

---

## 14. GRADE MAPPING REFERENCE

Scores are entered on a **0–100 scale**. The weighted average is computed across all graded subjects, then mapped to a letter grade.

| Average Range | Letter | Interpretation  |
|---------------|--------|-----------------|
| 90 – 100      | A      | Excellent        |
| 85 – 89.99    | A-     | Very Good        |
| 80 – 84.99    | B+     | Good+            |
| 75 – 79.99    | B      | Good             |
| 70 – 74.99    | B-     | Good-            |
| 65 – 69.99    | C+     | Satisfactory+    |
| 60 – 64.99    | C      | Satisfactory     |
| 55 – 59.99    | D+     | Passing+         |
| 50 – 54.99    | D      | Passing          |
| < 50          | F      | Failing          |

### Weighted Average Formula

```
Average = Σ(score_i × coeff_i) / Σ(coeff_i)

Example:
  Maths:   87.5 × 4 = 350.0
  Physics: 72.0 × 3 = 216.0
  English: 65.0 × 2 = 130.0
  ─────────────────────────
  Sum weighted = 696.0
  Sum coeff    = 9.0
  Average      = 696.0 / 9.0 = 77.33  →  B
```

---

*ACADEMIX — Academic Management System*
*Documentation generated for v1.0*
