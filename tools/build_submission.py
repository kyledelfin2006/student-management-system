"""Generate the CC 104 PDF report and PowerPoint from the implemented app."""
from pathlib import Path
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.pagesizes import A4
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, PageBreak, Image
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "dist"
OUT.mkdir(exist_ok=True)

sections = [
    ("Introduction and Background", "Teachers often receive student rosters as CSV files and then maintain separate attendance and score sheets. ClassRoster combines section rosters, student profiles, attendance, and assessments in one offline Java desktop application. It requires no internet connection or database server."),
    ("Project Objectives", "Provide a usable teacher login; maintain students and sections; import names from CSV directly into a chosen section; record attendance and assessment scores; support CRUD, search, sorting, clear, and exit; and demonstrate the required Java data structures and algorithms."),
    ("System Features and Functionalities", "The teacher creates a section such as S.E. 1st Year, imports a UTF-8 CSV roster, reviews valid and rejected rows, and confirms insertion. The Students page supports add, view, update, delete, live search, custom name/ID sorting, and binary ID search. Attendance records Present, Absent, or Late by date. Gradebook records assessments, maximum scores, scores, and remarks, then computes totals, average percentages, and letter grades. The fixed letter scale is A 90+, B 80+, C 70+, D 60+, and F below 60."),
    ("GUI Design and Screenshots", "The Java Swing interface uses a persistent left navigation menu and pages for Dashboard, Students, Sections, Attendance, and Gradebook. The dashboard shows totals and recent activity. CSV import uses a preview dialog with line-level errors. Captured screenshots of the pages and dialogs appear at the end of this report."),
    ("Data Structures and Algorithms Used", "ArrayList stores master students and other records. LinkedList stores ordered student IDs in each section. Stack stores recent activity in newest-first order. Queue stages valid CSV rows for FIFO import. Linear search filters students by name or ID. Binary search looks up an exact ID in a separately sorted copy. Bubble sort orders names; selection sort orders IDs. A recursive method counts members of the selected section. The searching and sorting methods are student-written."),
    ("Explanation of the Source Code", "Controller.Main starts the Swing app. UI.ClassRosterApp builds pages, handles forms, and connects actions to the data model. Core.School owns the in-memory collections, validation, CSV parser/exporter, search/sort/recursion methods, teacher password hash, and serialized local file storage. Successful changes are saved to data/classroster.dat by writing a temporary file and replacing the old file."),
    ("Conclusion and Recommendations", "ClassRoster meets the offline desktop and data-structure requirements while making CSV section enrollment the central workflow. A later release could add configurable grading scales, reports, or multiple teacher accounts. The current release deliberately uses a single local teacher account and Java collections with file persistence."),
]

styles = getSampleStyleSheet()
styles.add(ParagraphStyle(name="CoverTitleX", parent=styles["Title"], alignment=TA_CENTER, fontSize=23, leading=29, textColor=colors.HexColor("#203657"), spaceAfter=18))
styles.add(ParagraphStyle(name="BodyX", parent=styles["BodyText"], fontSize=10.5, leading=16, spaceAfter=12))
styles.add(ParagraphStyle(name="HeadingX", parent=styles["Heading2"], fontSize=14, leading=19, textColor=colors.HexColor("#203657"), spaceBefore=16, spaceAfter=8))
story = [Spacer(1, 90), Paragraph("CC 104 FINAL PROJECT", styles["CoverTitleX"]),
         Paragraph("ClassRoster: Offline Student and Section Manager", styles["CoverTitleX"]),
         Spacer(1, 38), Paragraph("Project Title: ClassRoster", styles["BodyX"]),
         Paragraph("Prepared by: [Enter group members]", styles["BodyX"]),
         Paragraph("Instructor: [Enter instructor]", styles["BodyX"]),
         Paragraph("Institution / Section: [Enter details]", styles["BodyX"]),
         PageBreak()]
for title, body in sections:
    story += [Paragraph(title, styles["HeadingX"]), Paragraph(body, styles["BodyX"])]
story += [Paragraph("CSV Roster Example", styles["HeadingX"]),
          Paragraph("Required headers: first_name,last_name. Optional: student_id,middle_name,email. Blank IDs are generated. Duplicate IDs and invalid rows appear in the preview and are not imported.", styles["BodyX"])]
rows = [["Requirement", "Implementation"],
        ["GUI and Login", "Swing pages and local teacher password hash"],
        ["Storage", "Java collections and serialized file; no SQL"],
        ["CRUD / Search / Sort", "Student forms, table, linear/binary search, bubble/selection sort"],
        ["Attendance / Grades", "Dated status records and assessment scorebook"]]
table = Table(rows, colWidths=[125, 340], repeatRows=1)
table.setStyle(TableStyle([("BACKGROUND", (0,0),(-1,0), colors.HexColor("#203657")),("TEXTCOLOR",(0,0),(-1,0),colors.white),
                           ("GRID",(0,0),(-1,-1),0.5,colors.HexColor("#d7dee7")),("VALIGN",(0,0),(-1,-1),"TOP"),
                           ("BOTTOMPADDING",(0,0),(-1,-1),8),("TOPPADDING",(0,0),(-1,-1),8)]))
story += [Spacer(1, 12), table]
shots = ROOT / "docs" / "screenshots"
story += [PageBreak(), Paragraph("GUI Screenshots", styles["HeadingX"])]
for label, filename in [("Login", "login.png"), ("Dashboard", "dashboard.png"),
                        ("Students", "students.png"), ("Sections", "sections.png"),
                        ("CSV Import Preview", "csv-preview.png"), ("Attendance", "attendance.png"),
                        ("Gradebook", "gradebook.png")]:
    path = shots / filename
    if path.exists():
        from PIL import Image as PILImage
        with PILImage.open(path) as original:
            width, height = original.size
        scale = min(470 / width, 285 / height)
        story += [Paragraph(label, styles["HeadingX"]), Image(str(path), width=width*scale, height=height*scale), Spacer(1, 8)]
pdf = OUT / "ClassRoster-Documentation.pdf"
SimpleDocTemplate(str(pdf), pagesize=A4, leftMargin=55, rightMargin=55, topMargin=50, bottomMargin=50).build(story)

slides = [
    ("ClassRoster", ["Offline Student and Section Manager", "CC 104 Final Project", "[Enter group members]"]),
    ("Problem and Goal", ["Teachers receive CSV class lists and manage records in separate files.", "Import names directly into a selected section.", "Track attendance and scores locally, with no network or database server."]),
    ("Main Workflow", ["Create S.E. 1st Year section", "Choose CSV and preview valid/rejected rows", "Confirm import; students appear in the section roster", "Search, sort, edit, export, or mark attendance"]),
    ("GUI Pages", ["Login and Dashboard", "Students and Sections", "CSV Preview", "Attendance and Gradebook"]),
    ("Collections", ["ArrayList: master records", "LinkedList: section student IDs", "Stack: recent activities", "Queue: pending CSV rows"]),
    ("Algorithms", ["Linear search: name or ID filter", "Binary search: exact ID on sorted copy", "Bubble sort: student name", "Selection sort: student ID", "Recursion: section member count"]),
    ("Attendance and Gradebook", ["Status by date: Present, Absent, Late", "Assessment name and maximum score", "Student score and remarks", "Read-only total, average, and letter grade"]),
    ("Storage and Validation", ["Java collections saved to a local serialized file", "Salted PBKDF2 teacher password hash", "Unique student IDs and validated fields", "No SQL or external database"]),
    ("Demonstration", ["Login and create a section", "Import CSV, then show Add / View / Update / Delete", "Demonstrate both sorts and both searches", "Mark attendance and enter a score", "Restart to show saved records"]),
]
prs = Presentation(); prs.slide_width=Inches(13.333); prs.slide_height=Inches(7.5)
for index, (title, bullets) in enumerate(slides):
    slide=prs.slides.add_slide(prs.slide_layouts[6])
    bg=slide.background.fill; bg.solid(); bg.fore_color.rgb=RGBColor(246,248,252)
    bar=slide.shapes.add_shape(1,0,0,Inches(13.333),Inches(.2)); bar.fill.solid(); bar.fill.fore_color.rgb=RGBColor(42,100,192); bar.line.fill.background()
    t=slide.shapes.add_textbox(Inches(.8),Inches(.6),Inches(11.8),Inches(.8)).text_frame
    t.text=title; t.paragraphs[0].font.size=Pt(32); t.paragraphs[0].font.bold=True; t.paragraphs[0].font.color.rgb=RGBColor(32,54,87)
    box=slide.shapes.add_textbox(Inches(1),Inches(1.8),Inches(11.2),Inches(4.9)).text_frame
    box.word_wrap=True
    for j, bullet in enumerate(bullets):
        p=box.paragraphs[0] if j==0 else box.add_paragraph()
        p.text="•  "+bullet; p.font.size=Pt(23 if index==0 else 20); p.font.color.rgb=RGBColor(39,49,65); p.space_after=Pt(21)
    foot=slide.shapes.add_textbox(Inches(.8),Inches(7.05),Inches(11.7),Inches(.25)).text_frame
    foot.text=f"CC 104 Final Project  •  {index+1}/{len(slides)+2}"; foot.paragraphs[0].font.size=Pt(10); foot.paragraphs[0].font.color.rgb=RGBColor(100,110,125)
for offset, (title, names) in enumerate([("GUI: Students and Sections", ["students.png", "sections.png"]),
                                          ("GUI: Attendance and Gradebook", ["attendance.png", "gradebook.png"])], 1):
    slide=prs.slides.add_slide(prs.slide_layouts[6])
    bg=slide.background.fill; bg.solid(); bg.fore_color.rgb=RGBColor(246,248,252)
    t=slide.shapes.add_textbox(Inches(.8),Inches(.4),Inches(11.8),Inches(.7)).text_frame
    t.text=title; t.paragraphs[0].font.size=Pt(30); t.paragraphs[0].font.bold=True; t.paragraphs[0].font.color.rgb=RGBColor(32,54,87)
    for x, name in zip((.5,6.8),names):
        path=shots/name
        if path.exists(): slide.shapes.add_picture(str(path),Inches(x),Inches(1.4),width=Inches(6.0))
    foot=slide.shapes.add_textbox(Inches(.8),Inches(7.05),Inches(11.7),Inches(.25)).text_frame
    foot.text=f"CC 104 Final Project  •  {len(slides)+offset}/{len(slides)+2}"
    foot.paragraphs[0].font.size=Pt(10); foot.paragraphs[0].font.color.rgb=RGBColor(100,110,125)
prs.save(OUT / "ClassRoster-Presentation.pptx")
print(pdf)
print(OUT / "ClassRoster-Presentation.pptx")
