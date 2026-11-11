package Core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/** Run with -ea from a temporary working directory. */
public class SchoolSmokeCheck {
    public static void main(String[] args) throws Exception {
        School school=new School();
        school.sections.add(new School.Section("S.E. 1st Year"));
        School.Student ana=new School.Student("2026-0002","Ana","","Reyes","","","","","","","");
        School.Student jose=new School.Student("2026-0001","Jose","","Santos","","","","","","","");
        School.validateStudent(ana); school.students.add(ana); school.students.add(jose);
        school.assign(ana.id,"S.E. 1st Year"); school.assign(jose.id,"S.E. 1st Year");
        assert school.recursiveSectionCount(school.section("S.E. 1st Year"))==2;
        assert school.linearSearch("reyes",null).size()==1;
        assert school.binaryById("2026-0001")==jose;
        assert school.bubbleByName(school.students).get(0)==ana;
        assert school.selectionById(school.students).get(0)==jose;
        Path csv=Path.of("roster.csv");
        Files.writeString(csv,"student_id,first_name,last_name\n,Lia,Cruz\n2026-0002,Other,Person\n");
        List<School.ImportRow> preview=school.previewCsv(csv);
        assert preview.size()==2 && preview.get(0).valid() && !preview.get(1).valid();
        school.assessments.add(new School.Assessment("Quiz","S.E. 1st Year",20));
        school.grades.add(new School.Grade(ana.id,"Quiz","S.E. 1st Year",18,""));
        school.grades.add(new School.Grade(jose.id,"Quiz","S.E. 1st Year",16,""));
        school.attendance.add(new School.Attendance(ana.id,LocalDate.now().toString(),"Present",""));
        school.attendance.add(new School.Attendance(jose.id,LocalDate.now().toString(),"Absent","Sick"));
        school.log("Imported two students into S.E. 1st Year");
        school.log("Marked today's attendance");
        assert school.gradeSummary(ana.id,"S.E. 1st Year").contains("90.0%");
        school.setPassword("teacher123".toCharArray());
        assert school.login("teacher","teacher123".toCharArray());
        school.save(); assert School.load().students.size()==2;
        System.out.println("School smoke check passed");
    }
}
