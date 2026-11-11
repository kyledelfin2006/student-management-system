# Implementation Plan: Offline Student and Section Manager

## 1. Recommended project

**Project title:** ClassRoster — Offline Student and Section Manager

Build a Java Swing desktop app for a teacher to manage student profiles, class sections, CSV roster imports, and attendance without a network connection or database server. The main use case is importing a class list such as **S.E. — 1st Year** into its section in one operation.

Assumption: the employee/time-record line is a sample project idea; this plan follows your preferred student-management system.

This fits the course requirements while keeping the first release achievable. Use Java collections in memory and save the data to a local serialized file. Do not use SQLite, H2, JDBC, or SQL because the assignment explicitly disallows database integration.

## 2. MVP scope

### MVP 1 — Class roster, attendance, and gradebook (recommended)

- Local teacher login with one preconfigured account; store a salted password hash, not a plain-text password.
- Dashboard with counts for students, sections, and today's attendance.
- Create, rename, and view sections, for example `S.E. 1st Year`.
- Student profile CRUD: student ID, first/middle/last name, optional email/phone, address, date of birth, guardian name/contact, and notes.
- Add or move a student to a section; show each section's roster in a table.
- Import CSV into a selected section, with a preview, row-level errors, duplicate-ID checks, and an import summary.
- Mark attendance by section and date: Present, Absent, or Late; allow an optional note for Absent/Late.
- Enter assessment names, maximum scores, student scores, and optional remarks; show total, average, and letter grade as read-only values using one documented grading scale.
- Search and filter by student ID or name, and filter rosters by section.
- Sort the roster by name or student ID using two student-written algorithms.
- Import and export roster CSV for backup and migration. Save and reload records locally; show clear success and error messages.
- Clear form fields and exit cleanly.

### MVP 2 — Follow-up enhancements (only after MVP 1 works)

- Add advanced reports, multiple teacher accounts, guardian communication, or configurable grading scales.
- Add extra profile and assessment workflows only if time remains or the instructor requires them.

Keep password recovery, notifications, and multi-teacher permissions out of MVP 1. Use a single local teacher account and one straightforward grading rule for the first release.

## 3. CSV roster import behavior

The teacher first selects or creates the destination section, then chooses a `.csv` file. The import screen previews the rows before committing them.

Use this template for importing a roster into the currently selected section:

```csv
student_id,first_name,middle_name,last_name,email
2026-0001,Ana,,Reyes,ana@example.edu
,Jose Miguel,,Santos,
```

- `first_name` and `last_name` are required. `student_id`, `middle_name`, and `email` are optional; phone can be added as a column if needed.
- If `student_id` is blank, generate an internal ID (use `YYYY-####` if that matches the school's format). If the school has a different required format, configure it before implementation.
- Reject rows with missing required names, invalid email values, or IDs already in the system. A repeated name is a warning, not an automatic duplicate, since two students can share a name.
- Show the CSV line number and reason for every rejected row.
- Let the teacher confirm the valid rows as one batch. Add each imported student to the master student list and add their ID to the selected section roster.
- Display imported, skipped, and rejected counts after the import.
- Support quoted fields and commas inside quoted fields. Keep the template to one student per line; multiline fields are outside MVP 1.

This supports both a complete student CSV and a names-only list. The teacher doesn't need a `section` column because the selected section is the import destination.

### Input behavior

- Require first and last names; allow letters, spaces, hyphens, and apostrophes; trim values before saving.
- Keep student ID unique. Accept the school's format if known, or generate an internal ID when importing names only.
- Validate optional email only when filled in. Format phone as `(###) ###-####`; keep address to 200 characters and notes to 500 characters.
- Date of birth must be a real date in the past. Guardian name/contact are optional.
- For grades, accept decimal scores from 0 through the assessment maximum; require a positive maximum score. Display computed total, average, and letter grade as non-editable fields.
- Attendance defaults to today and blocks future dates. Show a reason field when status is Absent or Late.
- Provide required-field indicators, inline error text, field limits/counters for long notes, logical tab order, and a clear button per form. Use Swing's native copy/paste/undo behavior.
- Filter roster search as the teacher types; a short Swing `Timer` delay is enough to avoid refreshing on every keystroke.

## 4. Data model and required course concepts

| Concept | Use in ClassRoster |
|---|---|
| `ArrayList<Student>` | Master student collection and the source for student CRUD. |
| `LinkedList<String>` | Ordered student IDs for each section roster. Resolve IDs against the master list when displaying a roster. |
| `Stack<Activity>` | Recent actions on the dashboard, such as student created, CSV imported, or attendance saved. This is an activity history, not undo. |
| `Queue<CsvRow>` | Hold validated CSV rows in import order for preview and sequential confirmation. |
| Linear search | Find by name or ID in the unsorted master list; demonstrate on the search screen. |
| Binary search | Find by ID in a separate list sorted by ID before searching. Do not call binary search on an unsorted list. |
| Bubble sort | Sort a roster by last name, then first name. |
| Selection sort | Sort a roster by student ID. |
| Recursion | Recursively count the students in the selected section for the section summary. Keep roster sizes small enough for this teaching demonstration. |

Write the required searching and sorting logic directly; do not use `Collections.sort`, `List.sort`, or built-in binary search for those demonstrations. Other collection operations are fine where the assignment doesn't require a custom algorithm.

Suggested records:

- `Student`: ID, first/middle/last name, optional email/phone/address/date of birth/guardian details/notes.
- `Section`: section name/code, year level, and a `LinkedList` of student IDs.
- `AttendanceRecord`: student ID, date, status, and optional note.
- `Assessment` and `GradeEntry`: assessment name/max score and per-student score/remarks.
- `Activity`: timestamp and a short description.
- `CsvRow`: parsed values and original line number for import feedback.

Avoid storing duplicate `Student` objects inside both the master list and sections. Keep the student list authoritative and let sections reference student IDs.

## 5. Screens and navigation

1. **Login:** username/password fields, validation, and a useful error message.
2. **Dashboard:** student/section totals, today's attendance summary, recent activity, and shortcuts.
3. **Sections:** create/select a section and open its roster.
4. **Roster:** searchable/sortable student table with Add, Update, Delete, Import CSV, and Clear actions.
5. **CSV preview:** destination section, row preview, validation results, Confirm Import, and Cancel.
6. **Attendance:** section/date selector and a roster table with status controls and optional notes.
7. **Gradebook:** assessment setup, score entry, and read-only total/average summary.

Reuse the existing Swing `CardLayout` navigation and panel styling. Keep validation messages beside the relevant form or in a clear dialog. Use a confirmation dialog before deleting a student or section.

## 6. Storage and application structure

- Keep the app offline. Persist students, sections, attendance, assessments, and scores in one serialized file under a local `data` directory, using the Java standard library.
- Load once at startup and save after successful changes. Write to a temporary file and replace the data file after serialization succeeds, so an interrupted write is less likely to corrupt the only copy.
- If loading fails, show a clear error and do not silently overwrite the existing file with empty data.
- Keep the existing Swing UI → Manager → Repository flow. Extend the current model and manager; add only the section, attendance, grade, and CSV types needed for MVP 1.
- Keep data validation in one shared utility. Trim text fields on save; require names; validate optional email only when present; prevent duplicate student IDs.
- Use native Swing controls and dialogs. Do not add a UI framework or a database dependency.

## 7. Implementation phases

### Phase 0 — Stabilize the current project

- Set the Maven executable main class to `Controller.Main`; the current `pom.xml` points to a library API class that is not present in this repository.
- Remove unused Spark Framework dependencies and library-specific leftovers after confirming they are not used by the student app.
- Rename the Maven artifact from `library-api-system` to a student-management name.
- Preserve the current Swing layout and existing user changes.

### Phase 1 — Student and section foundation

- Expand the `Student` model to support imported IDs, profile fields, and optional contact details; make the app's grade summary computed from assessments rather than manually entered.
- Add the single-teacher login and local credential hash.
- Add the `Section` model and section roster management.
- Extend persistence to load and save both student and section data.
- Update dashboard counts and roster tables; complete student add, view, update, and delete.

### Phase 2 — CSV import

- Add a file chooser and a CSV template/help action.
- Add roster CSV export using the same column names as the import template.
- Parse the header and rows; validate fields and track source line numbers.
- Preview valid and rejected rows; store valid rows in a FIFO queue.
- On confirmation, process the queue, assign missing IDs, update the master list and selected roster, then save once and show the result summary.
- Verify the import using a normal file, missing required values, repeated IDs, quoted commas, and a names-only CSV.

### Phase 3 — Search, sorting, and required algorithms

- Add case-insensitive linear search by name and ID.
- Add binary search by ID over an explicitly ID-sorted copy.
- Implement bubble sort by name and selection sort by ID; use copies for display sorting so the master collection order is unchanged.
- Add the recursive section-count operation and make the algorithm choice visible in the UI or in a short “Algorithms used” help panel for presentation.

### Phase 4 — Attendance, gradebook, and activity history

- Add attendance marking by selected section and date.
- Add assessment and score entry with computed read-only totals, averages, and letter grades.
- Save attendance and grade records alongside the other local data.
- Push successful operations onto the activity stack and display recent actions newest first.

### Phase 5 — Demo and submission package

- Walk through login, section creation, CSV import/export, CRUD, search, both sorts, binary search, attendance, grade entry, persistence after restart, and exit.
- Capture screenshots of every screen and the CSV preview/results.
- Prepare the required report sections and slides, including a short explanation of where each required data structure and algorithm is used.
- Package the runnable desktop app and source code. Add MVP 2 enhancements only after the MVP 1 demo works end to end.

## 8. Completion checklist

- [ ] Runs as a Java Swing desktop app and works without network access.
- [ ] No SQL or external database is used.
- [ ] A CSV roster can populate a chosen section, with a preview and useful row errors.
- [ ] Student and section data survive application restart.
- [ ] Add, view, update, delete, search, sort, clear, and exit all work.
- [ ] Attendance can be recorded for a section and date.
- [ ] Assessments and student scores can be entered; totals, averages, and letter grades are read-only and calculated correctly.
- [ ] Roster data can be exported to CSV for backup or migration.
- [ ] ArrayList, LinkedList, Stack, Queue, linear search, binary search, two custom sorts, and recursion are easy to point out in the code and explain in the presentation.
- [ ] Deliverables include source, runnable app/JAR, PDF documentation, screenshots, and presentation.

## 9. Implementation result

The implemented app is in `Core.School`, `UI.ClassRosterApp`, and `Controller.Main`. It uses the Java standard library and stores records in `data/classroster.dat`. The old library API and unused student panels have been removed. The executable JAR, PDF documentation, and PowerPoint are in `dist/`; the captured Swing screens are in `docs/screenshots/`.

The included `SchoolSmokeCheck` verifies the main algorithms, CSV validation, grade calculation, password check, and save/reload. The desktop screens were rendered from the Swing app with fictional demo records. The interactive GUI workflows should be rehearsed once on the demonstration computer before presentation.
