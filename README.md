# ClassRoster

Offline Java Swing student and section manager for the CC 104 final project.

## Run

Requires Java 21 or newer. From the repository root:

```powershell
java -jar 'dist\ClassRoster.jar'
```

If `java` is not on `PATH`, call `java.exe` from your JDK's `bin` folder.

On the first launch, create the local `teacher` password (at least six characters). Sign in with username `teacher`. The application saves records to `data/classroster.dat` relative to the current working directory. Keep a copy of that file for a complete backup.

If Maven is installed, `mvn package` also produces an executable JAR in `target/`.

## Import a section roster

1. Create a section such as **S.E. 1st Year**.
2. Choose **Import CSV** and select that section.
3. Choose a UTF-8 CSV file. Required headers: `first_name,last_name`. Optional: `student_id,middle_name,email`.
4. Review valid and rejected rows, then confirm. Missing IDs are generated as `YYYY-####`.

Example:

```csv
student_id,first_name,middle_name,last_name,email
2026-0001,Ana,,Reyes,ana@example.edu
,Jose Miguel,,Santos,
```

The CSV preview reports line numbers and validation errors. IDs must be unique. The selected section receives every confirmed valid row. **Export CSV** saves the current section or all students.

A names-only sample is available at [se-first-year.csv](examples/se-first-year.csv).

## Main features

- Student profiles, sections, roster import/export, search, two custom sorts, and binary ID search.
- Attendance by section and date, with Present/Absent/Late statuses.
- Assessments and scores, with computed total, average percentage, and letter grade.
- Local teacher login and file storage. No SQL, database server, or network service.

The gradebook calculates `sum(scores) / sum(maximum scores) × 100` for entered assessments. Letter grades use A ≥ 90, B ≥ 80, C ≥ 70, D ≥ 60, and F below 60.

## Build with the JDK directly

```powershell
New-Item -ItemType Directory -Force dist\classes | Out-Null
javac --release 21 -encoding UTF-8 -d dist\classes src\main\java\Core\School.java src\main\java\UI\ClassRosterApp.java src\main\java\Controller\Main.java
jar cfe dist\ClassRoster.jar Controller.Main -C dist\classes .
```

The JAR uses only the Java standard library. See [implementation-plan.md](docs/implementation-plan.md) for the complete feature and course-requirement mapping.
